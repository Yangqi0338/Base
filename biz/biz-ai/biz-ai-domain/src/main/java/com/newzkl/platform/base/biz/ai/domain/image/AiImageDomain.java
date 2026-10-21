package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageMetaApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiGenerateEventApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogContext;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogDomain;
import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMeta;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePrice;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSubmitResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWalletRes;
import com.newzkl.platform.base.biz.ai.model.event.AiGenerateEvent;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCapability;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 做图领域服务
 *
 * <p>编排生图主流程: 余额判断 → 预扣 → 提交供应商 → 落任务态 → 轮询结果/失败返还;
 * 每次模型调用尝试同步落一条调用日志供运营查询; 任务落 {@code ai_task}(bizType=IMAGE),
 * 与生视频共用一套状态机; 先审后调的内容审核与平台 OSS 存储(含水印)见方法内 TODO</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiImageDomain {

    /**
     * 提交供应商的最大尝试次数(1 次重试)
     */
    private static final int SUBMIT_MAX_ATTEMPTS = 1;

    /**
     * 生图业务类型
     */
    private static final AiEnum.TaskBizType BIZ_TYPE = AiEnum.TaskBizType.IMAGE;

    /**
     * 供应商生成类状态: 需回源供应商推进
     */
    private static final List<AiEnum.TaskStatus> POLLING_STATUSES =
            List.of(AiEnum.TaskStatus.PENDING, AiEnum.TaskStatus.GENERATING);

    /**
     * 待转存状态: 不查供应商, 只推进我方存储
     */
    private static final List<AiEnum.TaskStatus> STORING_STATUSES = List.of(AiEnum.TaskStatus.STORING);

    /**
     * 提交失败提示
     */
    private static final String MESSAGE_SUBMIT_FAILED = "模型调用失败，营销金已退回";

    /**
     * 提交结果未知提示
     * @ext 传输层异常时供应商可能已受理并计费, 不属明确失败, 故不返还营销金
     */
    private static final String MESSAGE_SUBMIT_UNKNOWN = "模型调用结果未知";

    /**
     * 出图结果为空提示
     * @ext 供应商判成功却无图, 不属明确失败, 故不返还营销金
     */
    private static final String MESSAGE_EMPTY_IMAGE = "供应商出图结果为空";

    /**
     * 转存超时提示
     * @ext 供应商已出图成功, 仅我方转存未成, 故不返还营销金
     */
    private static final String MESSAGE_TRANSFER_TIMEOUT = "图片转存超时";

    /**
     * 生成超时提示
     * @ext 供应商仍在生成未确认失败, 不属明确失败, 故不返还营销金
     */
    private static final String MESSAGE_TIMEOUT = "生成超时";

    /**
     * 输入摘要长度上限
     */
    private static final int SUMMARY_MAX_LENGTH = 200;

    /**
     * 输入图单边像素上限
     * @ext 供应商硬约束: 输入图宽和高均须在 240~8000 像素之间
     */
    private static final int IMAGE_PIXEL_MAX = 8000;

    /**
     * KB → 字节换算
     */
    private static final long BYTES_PER_KB = 1024L;

    private final AiTaskRepository taskRepository;
    private final AiImageSceneStrategyFactory strategyFactory;
    private final AiWalletApi walletApi;
    private final AiImageProviderApi providerApi;
    private final AiImageStorageApi storageApi;
    private final AiImageSettlementDomain settlement;
    private final AiTaskCallLogDomain callLogDomain;
    private final AiModelConfigApi modelConfigApi;
    private final AiMediaPriceDomain mediaPriceDomain;
    private final AiImageMetaApi imageMetaApi;
    private final AiGenerateEventApi eventApi;

    /**
     * 查做图钱包概览
     *
     * @param accountId 账号 ID
     * @return 营销金余额与各场景单张售价
     */
    public AiImageWalletRes wallet(Long accountId) {
        return new AiImageWalletRes(marketingBalance(accountId),
                unitPrice(AiEnum.MediaPriceCode.SCENE),
                unitPrice(AiEnum.MediaPriceCode.WHITE_BG),
                unitPrice(AiEnum.MediaPriceCode.MAIN_IMAGE_SET),
                unitPrice(AiEnum.MediaPriceCode.DETAIL_PAGE_SET));
    }

    /**
     * 查询营销金余额
     *
     * @param accountId 账号 ID
     * @return 余额
     */
    private Money marketingBalance(Long accountId) {
        return walletApi.marketingBalance(accountId);
    }

    /**
     * 取某价格档的单张售价
     *
     * @param code 价格档位
     * @return 单张售价(营收), 未配置返回 0
     */
    private Money unitPrice(AiEnum.MediaPriceCode code) {
        AiMediaPriceDTO price = mediaPriceDomain.query(code);
        return price == null || Money.isNull(price.getUnitPrice()) ? Money.ZERO : price.getUnitPrice();
    }

    /**
     * 查做图页可用模型及各场景能力参数
     *
     * <p>只含运行中模型与其已启用场景, 供前端按场景取模型与出图参数</p>
     *
     * @return 可用模型列表, 无可用模型返回空列表
     */
    public List<AiModelConfigRes> availableModels() {
        return modelConfigApi.availableModels(AiEnum.ModelType.IMAGE);
    }

    /**
     * 取模型名称(日志展示)
     *
     * @param modelId 模型 ID
     * @return 模型名称, 模型不存在返回 null
     */
    private String modelName(Long modelId) {
        if (modelId == null) {
            return null;
        }
        return modelConfigApi.modelNames(List.of(modelId)).get(modelId);
    }

    /**
     * 发起生图任务
     *
     * <p>先判余额(不足直接引导充值, 不落任务不扣费) → 落任务 → 预扣营销金 → 提交供应商(失败重试 1 次,
     * 仍失败返还并置失败); 同账号同幂等键复用已有任务, 不重复扣费; 前置校验被拦(未触达供应商)同样落一条
     * 0 成本 0 营收调用日志</p>
     *
     * @param accountId 账号 ID
     * @param req       发起请求
     * @return 发起结果
     */
    public AiImageGenerateRes create(Long accountId, AiImageDrawRequest req) {
        AiTaskDTO exist = taskRepository.getByIdempotentKey(BIZ_TYPE, accountId, req.getIdempotentKey());
        if (exist != null) {
            return new AiImageGenerateRes(exist.getTaskNo(), exist.getStatus(), statusName(exist.getStatus()),
                    exist.getCost(), walletApi.marketingBalance(accountId), "请勿重复提交");
        }

        AiImageDrawCommand command;
        AiImagePrice quote;
        try {
            com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO sceneConfig =
                    modelConfigApi.requireImageScene(req.getModelId(), req.getScene().name());
            AiImageSceneStrategy strategy = strategyFactory.get(req.getScene());
            command = strategy.build(req);
            command = applySceneDefaults(command, sceneConfig);
            validateSceneConfig(command, sceneConfig);
            validateImageMeta(command, sceneConfig);
            quote = quote(command);
            if (!quote.positive()) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "生图单价未配置或出图张数为0");
            }

            // TODO 商品图有效性校验(格式 jpg/png/webp、大小与分辨率下限): 上传走平台通用通道, 此处暂只校验非空
            if (walletApi.marketingBalance(accountId).smallerThan(quote.getRevenue())) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "营销金余额不足，请先充值");
            }
        } catch (PlatformException e) {
            // 未触达供应商即被拦下: 落一条 0 成本 0 营收日志, 异常照常抛给调用方
            recordIntercept(accountId, req, e);
            throw e;
        }

        // TODO 生成前内容审核: 提示词模板 + 上传商品图一起过审, 先审后调, 不过审不扣费不调模型
        String taskNo = String.valueOf(SnowflakeGenerator.getSnowflakeId());
        AiTaskDTO task = buildTask(accountId, taskNo, req, command, quote);
        // 1) 落任务 + 预扣: 同一事务
        settlement.reserve(task, quote.getRevenue());
        // 任务已落库即视为一次调用(后续失败/超时/拦截仍计入), 供 BI 统计
        eventApi.publish(new AiGenerateEvent(BIZ_TYPE, taskNo, accountId, task.getModelId(), task.getScene(),
                task.getQuantity(), LocalDateTime.now()));
        // 2) 调供应商: 必须在事务外, 否则后续任何回滚都会吞掉供应商已受理的任务, 平台白付模型成本
        SubmitOutcome outcome = submit(command, accountId, taskNo, quote);
        if (outcome.getProviderTaskId() == null) {
            // 明确拒绝才可确认未创建任务并返还; 结果未知时供应商可能已受理计费, 只置失败告警
            String message = outcome.isProviderRejected() ? MESSAGE_SUBMIT_FAILED : MESSAGE_SUBMIT_UNKNOWN;
            if (outcome.isProviderRejected()) {
                settlement.failAndRefund(task, null, message);
            } else {
                settlement.failWithoutRefund(task, null, message);
            }
            return new AiImageGenerateRes(taskNo, AiEnum.TaskStatus.FAILED,
                    statusName(AiEnum.TaskStatus.FAILED), quote.getRevenue(), walletApi.marketingBalance(accountId),
                    message);
        }
        if (!settlement.markGenerating(taskNo, outcome.getProviderTaskId(), outcome.getProviderTraceId(),
                outcome.getAttempts())) {
            // 供应商已受理但本地未落上供应商任务号: 该任务会被轮询判超时后返还, 平台损失一次模型成本
            log.error("生图任务提交后状态落库失败, 需人工核对 taskNo={} providerTaskId={}",
                    taskNo, outcome.getProviderTaskId());
        }
        return new AiImageGenerateRes(taskNo, AiEnum.TaskStatus.GENERATING,
                statusName(AiEnum.TaskStatus.GENERATING), quote.getRevenue(),
                walletApi.marketingBalance(accountId), null);
    }

    /**
     * 按场景与参数解析价格档并合计任务定价
     *
     * @param command 绘制指令(已完成默认值补齐与校验)
     * @return 任务定价快照
     */
    private AiImagePrice quote(AiImageDrawCommand command) {
        AiMediaPriceDTO price = mediaPriceDomain.requireConfigured(AiImagePricingRule.priceCode(command));
        return AiImagePricingRule.quote(new AiImagePrice(price.getUnitPrice(), price.getModelCost()), command);
    }

    /**
     * 按模型场景配置补齐绘图指令的默认出图参数
     *
     * <p>默认值不落库: 场景图人群开关未传时取场景扩展配置 peopleEnabled,
     * 出图比例未传时取场景配置 ratios 首项</p>
     *
     * @param command 场景策略装配的原始绘图指令
     * @param config   模型场景配置
     * @return 补齐默认值后的绘图指令
     */
    private static AiImageDrawCommand applySceneDefaults(AiImageDrawCommand command,
                                                         com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO config) {
        Boolean people = command.getPeople();
        if (command.getScene() == AiEnum.ImageScene.SCENE && people == null) {
            people = extPeopleEnabled(config.getExt());
        }
        String ratio = command.getRatio();
        if (StrUtil.isBlank(ratio) && config.getRatios() != null && !config.getRatios().isEmpty()) {
            ratio = config.getRatios().get(0);
        }
        return new AiImageDrawCommand(command.getModelId(), command.getScene(), command.getImageUrls(),
                command.getUserPrompt(), command.getLen(), ratio, people,
                command.getUserInput(), command.getBackground());
    }

    /**
     * 从场景扩展配置取人群策略默认开关
     *
     * @param ext 扩展配置 JSON
     * @return 人群策略开关, 未配置返回 null
     */
    private static Boolean extPeopleEnabled(String ext) {
        if (StrUtil.isBlank(ext)) {
            return null;
        }
        try {
            Boolean enabled = JSONUtil.parseObj(ext).getBool("peopleEnabled");
            return enabled == null ? null : enabled;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 校验输入图元信息(大小/格式/分辨率)是否在场景能力范围内
     *
     * <p>经图片地址取元信息, 取不到即拒绝, 避免绕过大小/格式/分辨率校验</p>
     *
     * @param command 绘图指令
     * @param config  模型场景配置
     */
    private void validateImageMeta(AiImageDrawCommand command,
                                   com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO config) {
        List<String> imageUrls = command.getImageUrls();
        if (imageUrls == null || imageUrls.isEmpty()) {
            return;
        }
        Integer sizeLimitKb = config.getInputImageSizeMaxKb();
        int minWidth = config.getInputImageWidthMin() == null ? 240 : config.getInputImageWidthMin();
        int maxWidth = config.getInputImageWidthMax() == null ? IMAGE_PIXEL_MAX : config.getInputImageWidthMax();
        int minHeight = config.getInputImageHeightMin() == null ? 240 : config.getInputImageHeightMin();
        int maxHeight = config.getInputImageHeightMax() == null ? IMAGE_PIXEL_MAX : config.getInputImageHeightMax();
        int ratioMax = config.getInputImageRatioMax() == null
                ? AiModelSceneCapability.IMAGE_RATIO_MAX : config.getInputImageRatioMax();
        List<String> formats = config.getSupportedFormats();
        for (String imageUrl : imageUrls) {
            AiImageMeta meta = imageMetaApi.query(imageUrl);
            if (meta == null) {
                log.warn("输入图元信息取不到, 拒绝生成 url={}", imageUrl);
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "输入图元信息读取失败, 请检查图片地址");
            }
            if (sizeLimitKb != null && meta.getSizeBytes() != null
                    && meta.getSizeBytes() > sizeLimitKb * BYTES_PER_KB) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "输入图大小超过模型场景限制");
            }
            if (formats != null && !formats.isEmpty()) {
                String format = StrUtil.isBlank(meta.getFormat()) ? formatOf(imageUrl) : meta.getFormat();
                if (format != null && formats.stream().noneMatch(item -> item.equalsIgnoreCase(format))) {
                    throw new PlatformException(BaseErrorCode.PARAM.getCode(), "输入图格式不在模型场景支持范围");
                }
            }
            if (meta.getWidth() != null && meta.getHeight() != null
                    && (meta.getWidth() < minWidth || meta.getHeight() < minHeight
                    || meta.getWidth() > maxWidth || meta.getHeight() > maxHeight)) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "输入图分辨率不在模型场景支持范围");
            }
            if (meta.getWidth() != null && meta.getHeight() != null) {
                checkAspect(meta.getWidth(), meta.getHeight(), ratioMax, "输入图宽高比不在模型场景支持范围");
            }
        }
    }

    /**
     * 从图片地址推断小写扩展名
     *
     * @param imageUrl 图片地址
     * @return 扩展名, 取不到返回 null
     */
    private static String formatOf(String imageUrl) {
        String name = FileUtil.getName(StrUtil.subBefore(imageUrl, '?', false));
        String ext = FileUtil.extName(name);
        return StrUtil.isBlank(ext) ? null : ext.toLowerCase();
    }

    /**
     * 校验绘图指令参数是否超出模型场景能力范围
     *
     * @param command 补齐默认值后的绘图指令
     * @param config  模型场景配置
     */
    private static void validateSceneConfig(AiImageDrawCommand command,
                                            com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO config) {
        if (config.getInputImageCount() != null && command.getImageUrls() != null
                && command.getImageUrls().size() > config.getInputImageCount()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品图数量超过模型场景限制");
        }
        String description = descriptionOf(command);
        if (config.getDescriptionLimit() != null && description != null
                && description.length() > config.getDescriptionLimit()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "描述文案超过模型场景限制");
        }
        if (command.getRatio() != null) {
            if (config.getRatios() == null || config.getRatios().isEmpty()) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "该场景不支持出图比例");
            }
            if (!config.getRatios().contains(command.getRatio())) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "出图比例不在模型场景支持范围");
            }
        }
        if (config.getOutputCountMin() != null
                && AiImagePricingRule.quantity(command) < config.getOutputCountMin()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "输出数量低于模型场景限制");
        }
        if (config.getOutputCountLimit() != null
                && AiImagePricingRule.quantity(command) > config.getOutputCountLimit()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "输出数量超过模型场景限制");
        }
        validateOutputSize(command, config);
    }

    /**
     * 按场景取描述文案
     *
     * @param command 绘图指令
     * @return 该场景的描述文案, 未填返回 null
     */
    private static String descriptionOf(AiImageDrawCommand command) {
        return switch (command.getScene()) {
            case SCENE, DETAIL_PAGE_SET -> command.getUserPrompt();
            case MAIN_IMAGE_SET -> command.getUserInput();
            case WHITE_BG -> command.getBackground() == null ? null : command.getBackground().getPrompt();
        };
    }

    /**
     * 校验出图比例换算出的像素与宽高比是否在场景配置范围
     *
     * <p>比例为空或不在场景支持范围时跳过, 由比例校验拦截; 宽高上下限与长短边比上限取自场景配置</p>
     *
     * @param command 绘图指令
     * @param config  模型场景配置
     */
    private static void validateOutputSize(AiImageDrawCommand command,
                                           com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO config) {
        int[] pixels = AiModelSceneCapability.ratioPixels(command.getScene(), command.getRatio());
        if (pixels == null) {
            return;
        }
        checkOutputWithin(config.getOutputWidthMin(), config.getOutputWidthMax(), pixels[0], "出图宽度");
        checkOutputWithin(config.getOutputHeightMin(), config.getOutputHeightMax(), pixels[1], "出图高度");
        checkAspect(pixels[0], pixels[1], config.getOutputRatioMax() == null
                ? AiModelSceneCapability.IMAGE_RATIO_MAX : config.getOutputRatioMax(), "出图宽高比不在模型场景支持范围");
    }

    /**
     * 校验单个方向的像素是否落在配置区间
     *
     * @param min   配置下限, 为空跳过
     * @param max   配置上限, 为空跳过
     * @param value 实际像素
     * @param label 方向展示名
     */
    private static void checkOutputWithin(Integer min, Integer max, int value, String label) {
        if (min != null && value < min) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), label + "低于模型场景限制");
        }
        if (max != null && value > max) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), label + "超过模型场景限制");
        }
    }

    /**
     * 校验宽高比是否超过长短边比上限
     *
     * <p>供应商要求宽高比落在 1:8~8:1, 两侧对称, 等价于长边不超过短边的上限倍数</p>
     *
     * @param width    宽
     * @param height   高
     * @param ratioMax 长短边比上限
     * @param message  越界提示
     */
    private static void checkAspect(int width, int height, int ratioMax, String message) {
        if (width <= 0 || height <= 0) {
            return;
        }
        long longSide = Math.max(width, height);
        long shortSide = Math.min(width, height);
        if (longSide > shortSide * ratioMax) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), message);
        }
    }

    /**
     * 推进未完成任务
     *
     * <p>服务端主动轮询入口: 逐条回源供应商收敛终态; 仍未出图且已超过阈值判为超时, 置失败并返还营销金;
     * 单条异常只记日志, 不影响整批, 交由下一轮重试</p>
     *
     * @param limit          单轮最多处理条数
     * @param timeoutSeconds 未出图判定超时的秒数
     * @return 本轮进入终态的任务数
     */
    public int pollUnfinished(int limit, long timeoutSeconds) {
        // 单轮总量控制在 limit 内: 生成类优先占额(回源最耗时且直接决定任务成败), 残余额度给滞后的转存类;
        // 生成批占满则本轮只推进生成, 转存批留待后续轮次
        List<AiTaskDTO> generating = taskRepository.listUnfinished(BIZ_TYPE, POLLING_STATUSES, limit);
        int finished = advanceBatch(generating, timeoutSeconds);
        int remain = limit - generating.size();
        if (remain <= 0) {
            return finished;
        }
        return finished + advanceBatch(taskRepository.listUnfinished(BIZ_TYPE, STORING_STATUSES, remain), timeoutSeconds);
    }

    /**
     * 批量推进同状态的一批任务
     *
     * <p>单条异常只记日志, 不影响整批</p>
     *
     * @param tasks          待推进任务
     * @param timeoutSeconds 超时阈值(秒)
     * @return 本轮进入终态的任务数
     */
    private int advanceBatch(List<AiTaskDTO> tasks, long timeoutSeconds) {
        int finished = 0;
        for (AiTaskDTO task : tasks) {
            try {
                if (advance(task, timeoutSeconds)) {
                    finished++;
                }
            } catch (Exception e) {
                log.warn("生图任务推进失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
            }
        }
        return finished;
    }

    /**
     * 推进单条任务到下一步
     *
     * @param task           任务
     * @param timeoutSeconds 超时阈值(秒)
     * @return 是否已进入终态
     */
    private boolean advance(AiTaskDTO task, long timeoutSeconds) {
        // 已出图待转存: 不查供应商, 直接推进我方存储
        if (task.getStatus() == AiEnum.TaskStatus.STORING) {
            return transferToStorage(task, timeoutSeconds);
        }
        // 已扣款但未提交成功(极端窗口): 无供应商任务号可回源, 超时即返还
        if (task.getProviderTaskId() == null) {
            return failWithTimeout(task, timeoutSeconds);
        }
        AiImageDrawResult result;
        try {
            result = providerApi.query(AiEnum.ImageScene.valueOf(task.getScene()), task.getProviderTaskId());
        } catch (Exception e) {
            log.warn("生图结果回源失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
            return false;
        }
        if (result.getStatus() == AiEnum.ImageDrawStatus.SUCCESS) {
            String shortfall = shortfallMessage(task, result);
            if (shortfall != null) {
                log.warn("生图出图张数不足 taskNo={}, {}", task.getTaskNo(), shortfall);
            }
            // 先落供应商原始链接并置转存中, 实际转存交给下一轮, 避免本轮回源批次阻塞在网络下载上
            if (taskRepository.updateGenerated(task.getTaskNo(), result.getImageUrls(), result.getDetailJson()) > 0) {
                recordFinal(task, AiEnum.TaskCallLogStatus.SUCCESS, shortfall);
            }
            return false;
        }
        if (result.getStatus() != AiEnum.ImageDrawStatus.GENERATING) {
            String message = failMessage(result);
            if (settlement.failAndRefund(task, result.getDetailJson(), message)) {
                recordFinal(task, logStatus(result.getStatus()), message);
            }
            return true;
        }
        // 供应商仍在生成: 超过阈值判超时, 否则留待下一轮
        return failWithTimeout(task, timeoutSeconds);
    }

    /**
     * 转存供应商图片到我方存储并置成功
     *
     * <p>下载与上传都是远程调用, 不能用数据库事务包住(远程写入无法随事务回滚);
     * 一致性由「转存中状态 + 按任务号固定的对象键」达成: 整批成功才落库对外可见,
     * 任一图片失败则整体不落库, 任务留在转存中由下一轮重试, 原始链接已在库不丢图;
     * 重试覆盖同一对象键, 不会产生多余文件; 超过阈值仍失败则置失败并告警但不返还
     * (模型已成功出图, 不属生图失败; 不设上限会永久卡在转存中)</p>
     *
     * @param task           任务
     * @param timeoutSeconds 转存超时阈值(秒)
     * @return 是否已进入终态
     */
    private boolean transferToStorage(AiTaskDTO task, long timeoutSeconds) {
        List<String> providerUrls = task.getProviderUrls();
        if (providerUrls == null || providerUrls.isEmpty()) {
            // 出图成功却没有图片: 无法对外展示, 但供应商已判成功不属明确失败, 置失败不返还
            if (settlement.failWithoutRefund(task, null, MESSAGE_EMPTY_IMAGE)) {
                recordFinal(task, AiEnum.TaskCallLogStatus.FAILED, MESSAGE_EMPTY_IMAGE);
                log.warn("生图出图结果为空未返还 taskNo={} accountId={}", task.getTaskNo(), task.getAccountId());
            }
            return true;
        }
        List<String> ossUrls;
        try {
            ossUrls = storageApi.transfer(task.getTaskNo(), providerUrls);
        } catch (Exception e) {
            if (timedOut(task, timeoutSeconds)) {
                // 供应商已成功出图, 转存未成不属生图失败: 置失败并告警, 不返还营销金
                if (settlement.failWithoutRefund(task, task.getResultDetail(), MESSAGE_TRANSFER_TIMEOUT)) {
                    recordFinal(task, AiEnum.TaskCallLogStatus.TIMEOUT, MESSAGE_TRANSFER_TIMEOUT);
                    log.warn("生图转存超时未返还 taskNo={} accountId={} cost={} count={}",
                            task.getTaskNo(), task.getAccountId(), task.getCost(), providerUrls.size());
                }
                return true;
            }
            // 保留转存中状态待下一轮重试; 图片已生成, 不返还也不置失败
            log.error("生图转存失败待重试 taskNo={} count={}, {}", task.getTaskNo(), providerUrls.size(), e.getMessage());
            return false;
        }
        if (taskRepository.updateStored(task.getTaskNo(), ossUrls) <= 0) {
            // 并发下已被其它轮次置成功, 视为完成
            log.warn("生图转存落库未命中 taskNo={}", task.getTaskNo());
        }
        log.info("生图转存完成 taskNo={} count={}", task.getTaskNo(), ossUrls.size());
        return true;
    }

    /**
     * 产出张数不足提示
     *
     * <p>供应商判成功但回图少于计费张数时, 在调用日志留下痕迹; 金额口径不变(按计费张数快照),
     * 详情页套图末位的拼合长图属附赠产出, 不计入张数比较</p>
     *
     * @param task   任务(携计费张数快照)
     * @param result 查询结果
     * @return 不足提示, 张数达标返回 null
     */
    private static String shortfallMessage(AiTaskDTO task, AiImageDrawResult result) {
        int expected = task.getQuantity() == null ? 0 : task.getQuantity();
        int actual = result.getImageUrls() == null ? 0 : result.getImageUrls().size();
        if (actual >= expected) {
            return null;
        }
        return StrUtil.format("出图张数不足: 实得 {} 张, 计费 {} 张", actual, expected);
    }

    /**
     * 超时收尾: 置失败 + 返还营销金(仅一次) + 落超时日志
     *
     * @param task           任务
     * @param timeoutSeconds 超时阈值(秒)
     * @return 是否已进入终态
     */
    private boolean failWithTimeout(AiTaskDTO task, long timeoutSeconds) {
        if (!timedOut(task, timeoutSeconds)) {
            return false;
        }
        if (!settlement.failWithoutRefund(task, null, MESSAGE_TIMEOUT)) {
            // 已被并发流转抢先, 视为终态
            return true;
        }
        recordFinal(task, AiEnum.TaskCallLogStatus.TIMEOUT, MESSAGE_TIMEOUT);
        log.warn("生图任务生成超时未返还 taskNo={} accountId={} cost={}",
                task.getTaskNo(), task.getAccountId(), task.getCost());
        return true;
    }

    /**
     * 任务是否超过未出图阈值
     *
     * @param task           任务
     * @param timeoutSeconds 超时阈值(秒)
     * @return 超过阈值返回 true
     */
    private static boolean timedOut(AiTaskDTO task, long timeoutSeconds) {
        return task.getCreateTime() != null
                && Duration.between(task.getCreateTime(), LocalDateTime.now()).getSeconds() >= timeoutSeconds;
    }

    /**
     * 提交供应商
     *
     * <p>只在供应商明确拒绝(可确认未创建任务)时重试; 传输层异常(超时/连接)结果未知,
     * 重试会在供应商侧产生孤儿任务让平台白付成本, 故直接判失败</p>
     *
     * @param command   绘制指令
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @param quote     任务定价快照
     * @return 提交结果(供应商任务号、调用追踪号 + 尝试次数)
     */
    private SubmitOutcome submit(AiImageDrawCommand command, Long accountId, String taskNo, AiImagePrice quote) {
        AiTaskCallLogContext logContext = attemptContext(command, accountId, taskNo, quote);
        int attempt = 0;
        // 供应商明确拒绝才可确认未创建任务(可返还); 传输层异常结果未知, 不得按明确失败处理
        boolean rejected = true;
        while (attempt < SUBMIT_MAX_ATTEMPTS) {
            attempt++;
            long startMs = System.currentTimeMillis();
            AiImageSubmitResult submitted = null;
            String errorMsg = null;
            rejected = false;
            try {
                submitted = providerApi.submit(command);
                if (submitted == null || submitted.getProviderTaskId() == null) {
                    errorMsg = "供应商未返回任务号";
                    rejected = true;
                }
            } catch (PlatformException e) {
                // 供应商明确拒绝: 未创建任务, 可安全重试
                errorMsg = e.getMessage();
                rejected = true;
            } catch (Exception e) {
                // 结果未知: 可能已被受理并计费, 不可重试
                errorMsg = e.getMessage();
            }
            if (submitted != null && submitted.getProviderTaskId() != null) {
                return new SubmitOutcome(submitted.getProviderTaskId(), submitted.getTraceId(), attempt, false);
            }
            log.warn("生图提交失败 taskNo={} attempt={} rejected={}, {}", taskNo, attempt, rejected, errorMsg);
            recordAttempt(logContext, attempt, System.currentTimeMillis() - startMs, errorMsg);
            if (!rejected) {
                log.warn("生图提交结果未知, 停止重试以避孤儿任务 taskNo={}", taskNo);
                break;
            }
        }
        return new SubmitOutcome(null, null, attempt, rejected);
    }

    /**
     * 落一条调用尝试日志
     *
     * <p>日志属旁路审计, 落库失败只记日志, 不得影响资金链路</p>
     *
     * @param context    日志上下文
     * @param attempt    第几次尝试
     * @param durationMs 耗时
     * @param errorMsg   失败原因
     */
    private void recordAttempt(AiTaskCallLogContext context, int attempt, long durationMs, String errorMsg) {
        try {
            callLogDomain.recordAttempt(context, attempt, durationMs, errorMsg);
        } catch (Exception e) {
            log.warn("生图调用日志落库失败 taskNo={}, {}", context.getTaskNo(), e.getMessage());
        }
    }

    /**
     * 补一条终态调用日志(成功/失败/超时/审核拦截)
     *
     * @param task     任务(含定价与尝试次数快照)
     * @param status   日志状态
     * @param errorMsg 失败原因
     */
    private void recordFinal(AiTaskDTO task, AiEnum.TaskCallLogStatus status, String errorMsg) {
        callLogDomain.recordFinal(finalContext(task), status, attemptOf(task),
                elapsedMs(task.getCreateTime()), errorMsg);
    }

    /**
     * 落一条发起前被拦截的调用日志
     *
     * <p>请求在触达供应商前被参数/配置/余额校验拦下, 无任务号, 成本与营收均为 0;
     * 日志属旁路审计, 落库失败只记日志, 不得改变抛给调用方的校验异常</p>
     *
     * @param accountId 账号 ID
     * @param req       发起请求
     * @param e         拦截异常
     */
    private void recordIntercept(Long accountId, AiImageDrawRequest req, PlatformException e) {
        try {
            AiEnum.ImageScene scene = req.getScene();
            AiTaskCallLogContext context = new AiTaskCallLogContext(BIZ_TYPE, accountId, null,
                    scene != null ? scene.name() : null, scene != null ? scene.getValue() : null,
                    modelName(req.getModelId()), Money.ZERO, Money.ZERO, null, null,
                    interceptSummary(req), e.getCode());
            callLogDomain.recordRejected(context, e.getMessage());
        } catch (Exception ex) {
            log.warn("生图拦截日志落库失败 accountId={}, {}", accountId, ex.getMessage());
        }
    }

    /**
     * 拦截场景的输入摘要(场景展示名 + 描述截断)
     *
     * @param req 发起请求
     * @return 摘要文本
     */
    private static String interceptSummary(AiImageDrawRequest req) {
        AiEnum.ImageScene scene = req.getScene();
        return StrUtil.format("{}|{}", scene != null ? scene.getValue() : null,
                StrUtil.maxLength(req.getUserPrompt(), SUMMARY_MAX_LENGTH));
    }

    /**
     * 提交阶段日志上下文(定价与张数按绘制指令快照)
     *
     * @param command   绘制指令
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @param quote     任务定价快照
     * @return 日志上下文
     */
    private AiTaskCallLogContext attemptContext(AiImageDrawCommand command, Long accountId,
                                               String taskNo, AiImagePrice quote) {
        return new AiTaskCallLogContext(BIZ_TYPE, accountId, taskNo,
                command.getScene().name(), command.getScene().getValue(), modelName(command.getModelId()),
                quote.getModelCost(), quote.getRevenue(), AiImagePricingRule.quantity(command), null, summaryOf(command),
                null);
    }

    /**
     * 终态日志上下文(取任务上已冻结的快照, 与扣费/返还同源)
     *
     * @param task 任务
     * @return 日志上下文
     */
    private AiTaskCallLogContext finalContext(AiTaskDTO task) {
        return new AiTaskCallLogContext(BIZ_TYPE, task.getAccountId(), task.getTaskNo(),
                task.getScene(), sceneValue(task.getScene()), modelName(task.getModelId()),
                task.getModelCost(), task.getCost(), task.getQuantity(),
                task.getProviderTaskId(), task.getRequestParams(), null);
    }

    /**
     * 任务的提交尝试次数
     *
     * @param task 任务
     * @return 尝试次数, 未落库视为 1 次
     */
    private static int attemptOf(AiTaskDTO task) {
        return task.getAttemptCount() != null ? task.getAttemptCount() : 1;
    }

    /**
     * 组装任务实体(消耗、成本与请求参数按快照冻结)
     *
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @param req       发起请求
     * @param command   绘制指令
     * @param quote     定价快照
     * @return 任务实体
     */
    private AiTaskDTO buildTask(Long accountId, String taskNo, AiImageDrawRequest req,
                               AiImageDrawCommand command, AiImagePrice quote) {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(taskNo);
        task.setBizType(BIZ_TYPE);
        task.setAccountId(accountId);
        task.setModelId(req.getModelId());
        task.setScene(req.getScene().name());
        task.setStatus(AiEnum.TaskStatus.PENDING);
        task.setCost(quote.getRevenue());
        task.setModelCost(quote.getModelCost());
        task.setQuantity(AiImagePricingRule.quantity(command));
        task.setRequestParams(JSONUtil.toJsonStr(command));
        task.setIdempotentKey(req.getIdempotentKey());
        return task;
    }

    /**
     * 供应商状态 → 日志状态
     *
     * @param status 供应商任务状态
     * @return 日志状态
     */
    private static AiEnum.TaskCallLogStatus logStatus(AiEnum.ImageDrawStatus status) {
        return switch (status) {
            case REVIEW_REJECTED -> AiEnum.TaskCallLogStatus.REVIEW_BLOCKED;
            case SUCCESS -> AiEnum.TaskCallLogStatus.SUCCESS;
            case GENERATING -> null;
            default -> AiEnum.TaskCallLogStatus.FAILED;
        };
    }

    /**
     * 输入摘要(场景 + 描述文案截断)
     *
     * @param command 绘制指令
     * @return 摘要文本
     */
    private static String summaryOf(AiImageDrawCommand command) {
        return StrUtil.format("{}|{}", command.getScene().getValue(),
                StrUtil.maxLength(descriptionOf(command), SUMMARY_MAX_LENGTH));
    }

    /**
     * 距任务创建时间的耗时
     *
     * @param start 创建时间
     * @return 毫秒数, 创建时间为空返回 0
     */
    private static long elapsedMs(LocalDateTime start) {
        return start == null ? 0L : Duration.between(start, LocalDateTime.now()).toMillis();
    }

    /**
     * 失败原因(供应商未给则按状态兜底)
     *
     * @param result 供应商结果
     * @return 展示文案
     */
    private String failMessage(AiImageDrawResult result) {
        return result.getErrorMsg() != null ? result.getErrorMsg() : result.getStatus().getValue();
    }

    /**
     * 状态展示名
     *
     * @param status 任务状态
     * @return 展示名
     */
    private static String statusName(AiEnum.TaskStatus status) {
        return status != null ? status.getValue() : null;
    }

    /**
     * 场景代码 → 生图场景枚举
     *
     * @param sceneCode 场景代码
     * @return 生图场景, 非生图场景码返回 null
     */
    private static AiEnum.ImageScene sceneOf(String sceneCode) {
        if (StrUtil.isBlank(sceneCode)) {
            return null;
        }
        for (AiEnum.ImageScene it : AiEnum.ImageScene.values()) {
            if (it.name().equals(sceneCode)) {
                return it;
            }
        }
        return null;
    }

    /**
     * 场景代码 → 场景展示名(写日志快照用)
     *
     * @param sceneCode 场景代码
     * @return 展示名, 非生图场景码返回原代码
     */
    private static String sceneValue(String sceneCode) {
        AiEnum.ImageScene scene = sceneOf(sceneCode);
        return scene != null ? scene.getValue() : sceneCode;
    }

    /**
     * 提交结果
     *
     * @param providerTaskId  供应商任务号, 全失败为空
     * @param providerTraceId 供应商调用追踪号, 全失败为空
     * @param attempts        提交尝试次数
     * @param providerRejected 是否供应商明确拒绝(可确认未创建任务)
     */
    private static final class SubmitOutcome {

        private final Long providerTaskId;
        private final String providerTraceId;
        private final int attempts;
        private final boolean providerRejected;

        private SubmitOutcome(Long providerTaskId, String providerTraceId, int attempts, boolean providerRejected) {
            this.providerTaskId = providerTaskId;
            this.providerTraceId = providerTraceId;
            this.attempts = attempts;
            this.providerRejected = providerRejected;
        }

        private Long getProviderTaskId() {
            return providerTaskId;
        }

        private String getProviderTraceId() {
            return providerTraceId;
        }

        private int getAttempts() {
            return attempts;
        }

        /**
         * 是否供应商明确拒绝
         *
         * @return 明文拒绝返回 true; 传输层异常导致结果未知返回 false
         */
        private boolean isProviderRejected() {
            return providerRejected;
        }
    }
}
