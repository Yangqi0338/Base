package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageMetaApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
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
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
     * 出图结果为空提示
     */
    private static final String MESSAGE_EMPTY_IMAGE = "供应商出图结果为空，营销金已退回";

    /**
     * 生成超时提示
     */
    private static final String MESSAGE_TIMEOUT = "生成超时，营销金已退回";

    /**
     * 生图模型/接口名(日志展示)
     * @ext TODO 生视频接入后按业务类型分别取模型名
     */
    private static final String MODEL_IMAGE_API = "绘图图片API";

    /**
     * 输入摘要长度上限
     */
    private static final int SUMMARY_MAX_LENGTH = 200;

    /**
     * 商详套图出图类型码: 商品首图
     * @ext 对应绘蛙出图类型, 与场景扩展配置 ext.imageTypes[].type 同口径
     */
    private static final int TYPE_COVER = 1;

    /**
     * 商详套图出图类型码: 商详套图
     * @ext 对应绘蛙出图类型, 与场景扩展配置 ext.imageTypes[].type 同口径
     */
    private static final int TYPE_DETAIL_SUIT = 5;

    /**
     * 输入图每边最小像素
     * @ext 供应商要求分辨率大于 400*400
     */
    private static final long BYTES_PER_KB = 1024L;

    private final AiTaskRepository taskRepository;
    private final AiImagePromptResolver promptResolver;
    private final AiImageSceneStrategyFactory strategyFactory;
    private final AiWalletApi walletApi;
    private final AiImageProviderApi providerApi;
    private final AiImageStorageApi storageApi;
    private final AiImageSettlementDomain settlement;
    private final AiTaskCallLogDomain callLogDomain;
    private final AiModelConfigApi modelConfigApi;
    private final AiMediaPriceDomain mediaPriceDomain;
    private final AiImageMetaApi imageMetaApi;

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
                unitPrice(AiEnum.MediaPriceCode.SUIT_BALANCED),
                unitPrice(AiEnum.MediaPriceCode.SUIT_PRO));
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
        return modelConfigApi.availableImageModels();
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
            String itemDescription = promptResolver.resolve(req.getScene(), req.getItemDescription());
            command = strategy.build(req, itemDescription);
            command = applySceneDefaults(command, req, sceneConfig);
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
        // 2) 调供应商: 必须在事务外, 否则后续任何回滚都会吞掉供应商已受理的任务, 平台白付模型成本
        SubmitOutcome outcome = submit(command, accountId, taskNo, quote);
        if (outcome.getProviderTaskId() == null) {
            // 3) 置失败 + 返还: 同一事务, 且条件更新命中才返还
            settlement.failAndRefund(task, null, MESSAGE_SUBMIT_FAILED);
            return new AiImageGenerateRes(taskNo, AiEnum.TaskStatus.FAILED,
                    statusName(AiEnum.TaskStatus.FAILED), quote.getRevenue(), walletApi.marketingBalance(accountId),
                    MESSAGE_SUBMIT_FAILED);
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
     * @param command 场景策略装配的原始绘图指令
     * @param request 生图统一入参
     * @param config  模型场景配置
     * @return 补齐默认值后的绘图指令
     */
    private static AiImageDrawCommand applySceneDefaults(AiImageDrawCommand command,
                                                          AiImageDrawRequest request,
                                                          com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO config) {
        String ratio = command.getRatio();
        String resolution = command.getResolution();
        // 默认值不落库: 请求未传时取各支持列表首项, 场景图与套图适用比例(换背景输出跟随原图, 套图不支持分辨率)
        if (command.getScene() == AiEnum.ImageScene.SCENE || command.getScene() == AiEnum.ImageScene.SUIT) {
            ratio = StrUtil.isBlank(request.getRatio()) && config.getRatios() != null
                    && !config.getRatios().isEmpty() ? config.getRatios().get(0) : ratio;
        }
        if (command.getScene() == AiEnum.ImageScene.SCENE) {
            resolution = StrUtil.isBlank(request.getResolution()) && config.getResolutions() != null
                    && !config.getResolutions().isEmpty() ? config.getResolutions().get(0) : resolution;
        }
        Integer count = command.getCount();
        // 默认值不落库: 场景图请求未传张数时取 1 张, 场景出图上限由 validateSceneConfig 校验
        if (command.getScene() == AiEnum.ImageScene.SCENE && request.getCount() == null) {
            count = 1;
        }
        AiImageDrawCommand result = new AiImageDrawCommand(command.getModelId(), command.getScene(),
                command.getImageUrls(), command.getItemDescription(), count, command.getSuit(),
                command.getBackground(), ratio, resolution);
        applySuitQualityDefault(result, request, config);
        return result;
    }

    /**
     * 商品套图质量档缺省由场景扩展配置驱动
     *
     * <p>默认值不落库: 取支持质量档列表首项</p>
     *
     * @param command 绘图指令
     * @param request 生图统一入参
     * @param config  模型场景配置
     */
    private static void applySuitQualityDefault(AiImageDrawCommand command, AiImageDrawRequest request,
                                                com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO config) {
        if (command.getScene() != AiEnum.ImageScene.SUIT || request.getSuit() == null
                || request.getSuit().getTaskQuality() != null || command.getSuit() == null) {
            return;
        }
        AiEnum.ImageTaskQuality quality = extSuitQualityDefault(config.getExt());
        if (quality != null) {
            command.getSuit().setTaskQuality(quality);
        }
    }

    /**
     * 从场景扩展配置取缺省质量档(支持质量档列表首项)
     *
     * @param ext 扩展配置 JSON
     * @return 质量档, 未配置或非法返回 null
     */
    private static AiEnum.ImageTaskQuality extSuitQualityDefault(String ext) {
        List<Integer> qualities = extIntList(ext, "supportedTaskQualities");
        return qualities.isEmpty() ? null : AiEnum.ImageTaskQuality.getByCode(qualities.get(0));
    }

    /**
     * 从场景扩展配置取整数列表
     *
     * @param ext 扩展配置 JSON
     * @param key 字段名
     * @return 整数列表, 未配置或非法返回空列表
     */
    private static List<Integer> extIntList(String ext, String key) {
        if (StrUtil.isBlank(ext)) {
            return List.of();
        }
        try {
            JSONArray array = JSONUtil.parseObj(ext).getJSONArray(key);
            return array == null ? List.of() : array.toList(Integer.class);
        } catch (Exception e) {
            return List.of();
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
        long minSizeBytes = (config.getInputImageSizeMinKb() == null ? 20 : config.getInputImageSizeMinKb()) * BYTES_PER_KB;
        int minWidth = config.getInputImageWidthMin() == null ? 400 : config.getInputImageWidthMin();
        int minHeight = config.getInputImageHeightMin() == null ? 400 : config.getInputImageHeightMin();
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
            if (meta.getSizeBytes() != null && meta.getSizeBytes() < minSizeBytes) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "input image size below model scene limit");
            }
            if (formats != null && !formats.isEmpty()) {
                String format = StrUtil.isBlank(meta.getFormat()) ? formatOf(imageUrl) : meta.getFormat();
                if (format != null && formats.stream().noneMatch(item -> item.equalsIgnoreCase(format))) {
                    throw new PlatformException(BaseErrorCode.PARAM.getCode(), "输入图格式不在模型场景支持范围");
                }
            }
            if (meta.getWidth() != null && meta.getHeight() != null
                    && (meta.getWidth() <= minWidth || meta.getHeight() <= minHeight)) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "输入图分辨率需大于 400*400");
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
        if (config.getDescriptionLimit() != null && command.getItemDescription() != null
                && command.getItemDescription().length() > config.getDescriptionLimit()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品描述超过模型场景限制");
        }
        if (config.getRatios() != null && !config.getRatios().isEmpty()
                && command.getRatio() != null && !config.getRatios().contains(command.getRatio())) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "图片比例不在模型场景支持范围");
        }
        if (config.getResolutions() != null && !config.getResolutions().isEmpty()
                && command.getResolution() != null && !config.getResolutions().contains(command.getResolution())) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "图片分辨率不在模型场景支持范围");
        }
        if (config.getOutputCountLimit() != null
                && AiImagePricingRule.quantity(command) > config.getOutputCountLimit()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "输出数量超过模型场景限制");
        }
        validateBackground(command, config);
        validateSuitQuality(command, config);
        validateSuitOutputTypes(command, config);
    }

    /**
     * 校验商详套图各出图类型的张数是否在场景扩展配置范围内
     *
     * <p>扩展配置未声明出图类型时不限制; 类型须在配置列表内, 张数不超过该类型出图张数上限</p>
     *
     * @param command 绘图指令
     * @param config  模型场景配置
     */
    private static void validateSuitOutputTypes(AiImageDrawCommand command,
                                               com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO config) {
        if (command.getScene() != AiEnum.ImageScene.SUIT || command.getSuit() == null) {
            return;
        }
        Map<Integer, Integer> allowed = extImageTypeMax(config.getExt());
        if (allowed.isEmpty()) {
            return;
        }
        checkSuitTypeCount(command.getSuit().getCoverCount(), TYPE_COVER, allowed, "商品首图");
        checkSuitTypeCount(command.getSuit().getDetailCount(), TYPE_DETAIL_SUIT, allowed, "商详套图");
    }

    /**
     * 校验单个出图类型的张数
     *
     * @param count   该类型张数, 空表示不产出该类型
     * @param type    出图类型码
     * @param allowed 配置允许的出图类型码 → 出图张数上限
     * @param label   类型展示名
     */
    private static void checkSuitTypeCount(Integer count, int type, Map<Integer, Integer> allowed, String label) {
        if (count == null) {
            return;
        }
        if (count <= 0) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), label + "张数须大于0");
        }
        Integer max = allowed.get(type);
        if (max == null) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), label + "出图类型不在模型场景支持范围");
        }
        if (count > max) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), label + "张数超过模型场景限制");
        }
    }

    /**
     * 从场景扩展配置取出图类型码 → 出图张数上限
     *
     * @param ext 扩展配置 JSON
     * @return 类型码映射, 未配置或非法返回空映射
     */
    private static Map<Integer, Integer> extImageTypeMax(String ext) {
        if (StrUtil.isBlank(ext)) {
            return Map.of();
        }
        try {
            JSONArray array = JSONUtil.parseObj(ext).getJSONArray("imageTypes");
            if (array == null) {
                return Map.of();
            }
            Map<Integer, Integer> max = new LinkedHashMap<>();
            for (Object item : array) {
                if (item instanceof JSONObject type) {
                    Integer code = type.getInt("type");
                    Integer outputSizeMax = type.getInt("outputSizeMax");
                    if (code != null && outputSizeMax != null) {
                        max.put(code, outputSizeMax);
                    }
                }
            }
            return max;
        } catch (Exception e) {
            return Map.of();
        }
    }

    /**
     * 校验商详套图质量档是否在场景扩展配置支持范围内
     *
     * <p>扩展配置未声明支持质量档时不限制</p>
     *
     * @param command 绘图指令
     * @param config  模型场景配置
     */
    private static void validateSuitQuality(AiImageDrawCommand command,
                                           com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO config) {
        if (command.getScene() != AiEnum.ImageScene.SUIT || command.getSuit() == null
                || command.getSuit().getTaskQuality() == null) {
            return;
        }
        List<Integer> supported = extIntList(config.getExt(), "supportedTaskQualities");
        if (supported.isEmpty()) {
            return;
        }
        if (!supported.contains(command.getSuit().getTaskQuality().getCode())) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "生图质量档不在模型场景支持范围");
        }
    }

    /**
     * 校验白底图专属参数
     *
     * <p>背景提示词长度按场景 descriptionLimit 校验; 商品类目当前固定取 OTHER, 不做白名单校验</p>
     *
     * @param command 绘图指令
     * @param config  模型场景配置
     */
    private static void validateBackground(AiImageDrawCommand command,
                                          com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO config) {
        if (command.getScene() != AiEnum.ImageScene.WHITE_BG || command.getBackground() == null) {
            return;
        }
        String prompt = command.getBackground().getPrompt();
        if (config.getDescriptionLimit() != null && prompt != null
                && prompt.length() > config.getDescriptionLimit()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "背景提示词超过模型场景限制");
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
        // 分两批捡取: 生成类任务会被超时收尾, 转存类任务只重试存储;
        // 混在一批里会让积压的转存任务挤占额度, 导致生成中的任务迟迟不能推进
        int finished = advanceBatch(taskRepository.listUnfinished(BIZ_TYPE, POLLING_STATUSES, limit), timeoutSeconds);
        finished += advanceBatch(taskRepository.listUnfinished(BIZ_TYPE, STORING_STATUSES, limit), timeoutSeconds);
        return finished;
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
            return transferToStorage(task);
        }
        // 已扣款但未提交成功(极端窗口): 无供应商任务号可回源, 超时即返还
        if (task.getProviderTaskId() == null) {
            return failWithTimeout(task, timeoutSeconds);
        }
        AiImageDrawResult result;
        try {
            result = providerApi.query(task.getProviderTaskId());
        } catch (Exception e) {
            log.warn("生图结果回源失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
            return false;
        }
        if (result.getStatus() == AiEnum.ImageDrawStatus.SUCCESS) {
            // 先落供应商原始链接并置转存中, 实际转存交给下一轮, 避免本轮回源批次阻塞在网络下载上
            if (taskRepository.updateGenerated(task.getTaskNo(), result.getImageUrls(), result.getDetailJson()) > 0) {
                recordFinal(task, AiEnum.TaskCallLogStatus.SUCCESS, null);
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
     * 重试覆盖同一对象键, 不会产生多余文件</p>
     *
     * @param task 任务
     * @return 是否已进入终态
     */
    private boolean transferToStorage(AiTaskDTO task) {
        List<String> providerUrls = task.getProviderUrls();
        if (providerUrls == null || providerUrls.isEmpty()) {
            // 出图成功却没有图片: 无法对外展示, 按失败收尾并返还
            if (settlement.failAndRefund(task, null, MESSAGE_EMPTY_IMAGE)) {
                recordFinal(task, AiEnum.TaskCallLogStatus.FAILED, MESSAGE_EMPTY_IMAGE);
            }
            return true;
        }
        List<String> ossUrls;
        try {
            ossUrls = storageApi.transfer(task.getTaskNo(), providerUrls);
        } catch (Exception e) {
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
        if (!settlement.failAndRefund(task, null, MESSAGE_TIMEOUT)) {
            // 已被并发流转抢先, 视为终态, 不重复返还
            return true;
        }
        recordFinal(task, AiEnum.TaskCallLogStatus.TIMEOUT, MESSAGE_TIMEOUT);
        log.warn("生图任务超时已返还 taskNo={} accountId={} cost={}",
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
        while (attempt < SUBMIT_MAX_ATTEMPTS) {
            attempt++;
            long startMs = System.currentTimeMillis();
            AiImageSubmitResult submitted = null;
            String errorMsg = null;
            boolean providerRejected = false;
            try {
                submitted = providerApi.submit(command);
                if (submitted == null || submitted.getProviderTaskId() == null) {
                    errorMsg = "供应商未返回任务号";
                    providerRejected = true;
                }
            } catch (PlatformException e) {
                // 供应商明确拒绝: 未创建任务, 可安全重试
                errorMsg = e.getMessage();
                providerRejected = true;
            } catch (Exception e) {
                // 结果未知: 可能已被受理并计费, 不可重试
                errorMsg = e.getMessage();
            }
            if (submitted != null && submitted.getProviderTaskId() != null) {
                return new SubmitOutcome(submitted.getProviderTaskId(), submitted.getTraceId(), attempt);
            }
            log.warn("生图提交失败 taskNo={} attempt={} providerRejected={}, {}",
                    taskNo, attempt, providerRejected, errorMsg);
            recordAttempt(logContext, attempt, System.currentTimeMillis() - startMs, errorMsg);
            if (!providerRejected) {
                log.warn("生图提交结果未知, 停止重试以避孤儿任务 taskNo={}", taskNo);
                break;
            }
        }
        return new SubmitOutcome(null, null, attempt);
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
                    MODEL_IMAGE_API, Money.ZERO, Money.ZERO, null, null,
                    interceptSummary(req), e.getCode(), null);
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
                StrUtil.maxLength(req.getItemDescription(), SUMMARY_MAX_LENGTH));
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
    private static AiTaskCallLogContext attemptContext(AiImageDrawCommand command, Long accountId,
                                                      String taskNo, AiImagePrice quote) {
        return new AiTaskCallLogContext(BIZ_TYPE, accountId, taskNo,
                command.getScene().name(), command.getScene().getValue(), MODEL_IMAGE_API,
                quote.getModelCost(), quote.getRevenue(), AiImagePricingRule.quantity(command), null, summaryOf(command),
                null, null);
    }

    /**
     * 终态日志上下文(取任务上已冻结的快照, 与扣费/返还同源)
     *
     * @param task 任务
     * @return 日志上下文
     */
    private static AiTaskCallLogContext finalContext(AiTaskDTO task) {
        return new AiTaskCallLogContext(BIZ_TYPE, task.getAccountId(), task.getTaskNo(),
                task.getScene(), sceneValue(task.getScene()), MODEL_IMAGE_API,
                task.getModelCost(), task.getCost(), task.getQuantity(),
                task.getProviderTaskId(), task.getRequestParams(), null, task.getProviderTraceId());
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
     * 输入摘要(场景 + 提示词截断)
     *
     * @param command 绘制指令
     * @return 摘要文本
     */
    private static String summaryOf(AiImageDrawCommand command) {
        String text = command.getItemDescription();
        if (command.getScene() == AiEnum.ImageScene.WHITE_BG && command.getBackground() != null) {
            text = command.getBackground().getPrompt();
        }
        return StrUtil.format("{}|{}", command.getScene().getValue(),
                StrUtil.maxLength(text, SUMMARY_MAX_LENGTH));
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
     */
    private static final class SubmitOutcome {

        private final Long providerTaskId;
        private final String providerTraceId;
        private final int attempts;

        private SubmitOutcome(Long providerTaskId, String providerTraceId, int attempts) {
            this.providerTaskId = providerTaskId;
            this.providerTraceId = providerTraceId;
            this.attempts = attempts;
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
    }
}
