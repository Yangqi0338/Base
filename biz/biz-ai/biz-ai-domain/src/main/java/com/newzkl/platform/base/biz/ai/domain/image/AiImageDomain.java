package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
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
import com.newzkl.platform.base.biz.ai.model.image.AiImageBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDesignResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMeta;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePrice;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSubmitResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWalletRes;
import com.newzkl.platform.base.biz.ai.model.event.AiGenerateEvent;
import com.newzkl.platform.base.biz.ai.model.event.AiTaskFinishEvent;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.model.AiModelDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCapability;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.common.core.ai.gateway.AiImageGateway;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 做图领域服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiImageDomain {

    /**
     * 提交供应商的最大尝试次数(当前不重试)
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
    private static final String MESSAGE_SUBMIT_FAILED = "模型调用失败，算力已退回";

    /**
     * 提交结果未知提示
     * @ext 传输层异常时供应商可能已受理并计费, 不属明确失败, 故不返还算力
     */
    private static final String MESSAGE_SUBMIT_UNKNOWN = "模型调用结果未知";

    /**
     * 批量创建单项异常提示
     */
    private static final String MESSAGE_BATCH_CREATE_FAILED = "任务创建失败，请稍后重试";

    /**
     * 出图结果为空提示
     * @ext 供应商判成功却无图, 不属明确失败, 故不返还算力
     */
    private static final String MESSAGE_EMPTY_IMAGE = "供应商出图结果为空";

    /**
     * 转存超时提示
     * @ext 供应商已出图成功, 仅我方转存未成, 故不返还算力
     */
    private static final String MESSAGE_TRANSFER_TIMEOUT = "图片转存超时";

    /**
     * 生成超时提示
     * @ext 供应商仍在生成未确认失败, 不属明确失败, 故不返还算力
     */
    private static final String MESSAGE_TIMEOUT = "生成超时";

    /**
     * 输入摘要长度上限
     */
    private static final int SUMMARY_MAX_LENGTH = 200;

    /**
     * 图片设计支持的供应商代码
     */
    private static final String SUPPORTED_DESIGN_PROVIDER = "qwen";

    /**
     * 图片设计转存中提示
     */
    private static final String MESSAGE_DESIGN_STORING = "图片已生成，正在转存，请稍后在创作记录查看";

    /**
     * 图片设计替代文本长度上限
     */
    private static final int DESIGN_ALT_MAX_LENGTH = 100;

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
    private final AiImageGateway imageGateway;

    /**
     * 查做图钱包概览
     *
     * @param accountId 账号 ID
     * @return 算力余额与各场景单张售价
     */
    public AiImageWalletRes wallet(Long accountId) {
        return new AiImageWalletRes(walletApi.computingBalance(accountId),
                unitPrice(AiEnum.MediaPriceCode.SCENE),
                unitPrice(AiEnum.MediaPriceCode.WHITE_BG),
                unitPrice(AiEnum.MediaPriceCode.MAIN_IMAGE_SET),
                unitPrice(AiEnum.MediaPriceCode.DETAIL_PAGE_SET),
                unitPrice(AiEnum.MediaPriceCode.IMAGE_DESIGN));
    }

    /**
     * 取某价格档的单张售价
     *
     * @param code 价格档位
     * @return 单张售价(算力), 未配置返回 0
     */
    private Long unitPrice(AiEnum.MediaPriceCode code) {
        AiMediaPriceDTO price = mediaPriceDomain.query(code);
        return price == null || price.getUnitPrice() == null ? 0L : price.getUnitPrice();
    }

    /**
     * 查做图页可用模型及各场景能力参数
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
     * <p>单次入口保留原有幂等预检, 通过后复用批量创建逻辑, 视为单任务批次</p>
     *
     * @param accountId 账号 ID
     * @param req       发起请求
     * @return 发起结果
     */
    public AiImageGenerateRes create(Long accountId, AiImageDrawRequest req) {
        AiTaskDTO exist = taskRepository.getByIdempotentKey(BIZ_TYPE, accountId, req.getIdempotentKey());
        if (exist != null) {
            return existingResult(accountId, exist);
        }
        return createBatch(accountId, List.of(req)).getTasks().get(0);
    }

    /**
     * 批量发起生图任务
     *
     * <p>先统一校验全部任务并汇总消耗, 余额不足整体拒绝; 通过后逐任务独立落库、扣费并提交供应商,
     * 单个任务异常不阻断后续任务</p>
     *
     * @param accountId 账号 ID
     * @param requests  绘制请求列表
     * @return 批次号与逐任务结果
     */
    public AiImageBatchGenerateRes createBatch(Long accountId, List<AiImageDrawRequest> requests) {
        List<PreparedDraw> prepared = new ArrayList<>(requests.size());
        long totalCost = 0L;
        for (AiImageDrawRequest req : requests) {
            PreparedDraw item;
            try {
                item = prepareDraw(accountId, req);
            } catch (PlatformException | BusinessException e) {
                // 未触达供应商即被拦下: 落一条 0 成本 0 营收日志, 异常照常抛给调用方
                recordIntercept(accountId, req, e);
                throw e;
            }
            prepared.add(item);
            totalCost += item.quote().getRevenue();
        }
        ThrowsException.isTrue(totalCost > walletApi.computingBalance(accountId),
                FinanceErrorCode.COMPUTING_BALANCE_NOT_ENOUGH);
        String batchNo = String.valueOf(SnowflakeGenerator.getSnowflakeId());
        List<AiImageGenerateRes> results = new ArrayList<>(requests.size());
        for (int index = 0; index < requests.size(); index++) {
            AiImageDrawRequest req = requests.get(index);
            PreparedDraw item = prepared.get(index);
            try {
                results.add(createPrepared(accountId, req, item, batchNo));
            } catch (BusinessException e) {
                log.warn("批量生图任务创建未通过 batchNo={} index={} reason={}", batchNo, index, e.getMessage());
                results.add(failedResult(accountId, item.quote(), e.getMessage()));
            } catch (RuntimeException e) {
                log.error("批量生图任务创建异常 batchNo={} index={} idempotentKey={}",
                        batchNo, index, req.getIdempotentKey(), e);
                results.add(failedResult(accountId, item.quote(), MESSAGE_BATCH_CREATE_FAILED));
            }
        }
        return new AiImageBatchGenerateRes(batchNo, totalCost, results);
    }

    /**
     * 按预检结果创建单个生图任务
     *
     * @param accountId 账号 ID
     * @param req       发起请求
     * @param prepared  已校验指令与定价快照
     * @param batchNo   批次号
     * @return 发起结果
     */
    private AiImageGenerateRes createPrepared(Long accountId, AiImageDrawRequest req,
                                              PreparedDraw prepared, String batchNo) {
        AiTaskDTO exist = taskRepository.getByIdempotentKey(BIZ_TYPE, accountId, req.getIdempotentKey());
        if (exist != null) {
            return existingResult(accountId, exist);
        }
        AiImageDrawCommand command = prepared.command();
        AiImagePrice quote = prepared.quote();

        // TODO 生成前内容审核: 提示词模板 + 上传商品图一起过审, 先审后调, 不过审不扣费不调模型
        String taskNo = String.valueOf(SnowflakeGenerator.getSnowflakeId());
        AiTaskDTO task = buildTask(accountId, taskNo, req, command, quote, batchNo);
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
                    statusName(AiEnum.TaskStatus.FAILED), quote.getRevenue(), walletApi.computingBalance(accountId),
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
                walletApi.computingBalance(accountId), null);
    }

    /**
     * 幂等命中的发起结果
     *
     * @param accountId 账号 ID
     * @param task      既有任务
     * @return 发起结果
     */
    private AiImageGenerateRes existingResult(Long accountId, AiTaskDTO task) {
        return new AiImageGenerateRes(task.getTaskNo(), task.getStatus(), statusName(task.getStatus()),
                task.getCost(), walletApi.computingBalance(accountId), "请勿重复提交");
    }

    /**
     * 批量创建单项失败结果
     *
     * @param accountId 账号 ID
     * @param quote     任务定价快照
     * @param message   失败提示
     * @return 失败结果
     */
    private AiImageGenerateRes failedResult(Long accountId, AiImagePrice quote, String message) {
        return new AiImageGenerateRes(null, AiEnum.TaskStatus.FAILED,
                statusName(AiEnum.TaskStatus.FAILED), quote.getRevenue(),
                walletApi.computingBalance(accountId),
                StrUtil.blankToDefault(message, MESSAGE_BATCH_CREATE_FAILED));
    }

    /**
     * 图片设计同步生图
     *
     * <p>复用既有任务、取价、预扣、调用日志与平台存储转存; 供应商明确拒绝返还算力,
     * 超时/结果未知不返还; 转存失败保持转存中, 由既有轮询继续</p>
     *
     * @param accountId 账号 ID
     * @param req       绘制请求
     * @return 生图结果
     */
    public AiImageDesignResult drawDesign(Long accountId, AiImageDrawRequest req) {
        AiTaskDTO exist = taskRepository.getByIdempotentKey(BIZ_TYPE, accountId, req.getIdempotentKey());
        if (exist != null) {
            return idempotentDesignResult(accountId, req, exist);
        }

        AiModelDTO model = modelConfigApi.requireImageModel(req.getModelId());
        ThrowsException.isFalse(SUPPORTED_DESIGN_PROVIDER.equalsIgnoreCase(model.getProviderCode()),
                BaseErrorCode.PARAM.getCode(), "该模型不支持图片设计");

        PreparedDraw prepared;
        try {
            prepared = prepareDraw(accountId, req);
        } catch (PlatformException | BusinessException e) {
            recordIntercept(accountId, req, e);
            throw e;
        }
        AiImageDrawCommand command = prepared.command();
        AiImagePrice quote = prepared.quote();

        String taskNo = String.valueOf(SnowflakeGenerator.getSnowflakeId());
        // 图片设计不参与批量生成, 批次号保持为空
        AiTaskDTO task = buildTask(accountId, taskNo, req, command, quote, null);
        settlement.reserve(task, quote.getRevenue());
        eventApi.publish(new AiGenerateEvent(BIZ_TYPE, taskNo, accountId, task.getModelId(), task.getScene(),
                task.getQuantity(), LocalDateTime.now()));

        long startMs = System.currentTimeMillis();
        AiTaskCallLogContext logContext = attemptContext(command, accountId, taskNo, quote);
        String providerUrl;
        try {
            providerUrl = callDesignGateway(command, model);
        } catch (BusinessException e) {
            String message = designFailMessage(e.getMessage(), true);
            settlement.failAndRefund(task, null, message);
            recordDesignFinal(logContext, AiEnum.TaskCallLogStatus.FAILED, startMs, message);
            return failedDesignResult(accountId, taskNo, quote, message);
        } catch (Exception e) {
            String message = designFailMessage(e.getMessage(), false);
            settlement.failWithoutRefund(task, null, message);
            recordDesignFinal(logContext, AiEnum.TaskCallLogStatus.FAILED, startMs, message);
            return failedDesignResult(accountId, taskNo, quote, message);
        }

        if (taskRepository.updateGenerated(taskNo, List.of(providerUrl), null) <= 0) {
            log.warn("图片设计出图落库未命中 taskNo={}", taskNo);
        }
        recordDesignFinal(logContext, AiEnum.TaskCallLogStatus.SUCCESS, startMs, null);

        List<String> storedUrls;
        try {
            storedUrls = storageApi.transfer(taskNo, List.of(providerUrl));
        } catch (Exception e) {
            log.error("图片设计转存失败 taskNo={}, {}", taskNo, e.getMessage());
            return new AiImageDesignResult(taskNo, AiEnum.TaskStatus.STORING, null, null, null,
                    designAlt(command.getUserPrompt()), quote.getRevenue(),
                    walletApi.computingBalance(accountId), MESSAGE_DESIGN_STORING);
        }
        if (storedUrls == null || storedUrls.isEmpty()) {
            log.error("图片设计转存结果为空 taskNo={}", taskNo);
            return new AiImageDesignResult(taskNo, AiEnum.TaskStatus.STORING, null, null, null,
                    designAlt(command.getUserPrompt()), quote.getRevenue(),
                    walletApi.computingBalance(accountId), MESSAGE_DESIGN_STORING);
        }
        boolean saved = taskRepository.updateStored(taskNo, storedUrls) > 0;
        String imageUrl = storedUrls.get(0);
        AiImageMeta meta = designImageMeta(taskNo, imageUrl);
        if (saved) {
            // 同步设计成功即成功终态: 旁路投递跑马灯完成事件, 投递失败不回滚任务
            eventApi.publishFinish(new AiTaskFinishEvent(taskNo, accountId, command.getScene().name(),
                    1, command.getSpuId(), LocalDateTime.now(), null, null));
        } else {
            // 并发下已被其它轮次置成功, 视为完成但不重复发送完成事件
            log.warn("图片设计转存落库未命中 taskNo={}", taskNo);
        }
        return new AiImageDesignResult(taskNo, AiEnum.TaskStatus.SUCCESS, imageUrl,
                meta == null ? null : meta.getWidth(), meta == null ? null : meta.getHeight(),
                designAlt(command.getUserPrompt()), quote.getRevenue(),
                walletApi.computingBalance(accountId), null);
    }

    /**
     * 调用图片设计网关
     *
     * @param command 绘制指令
     * @param model   模型配置
     * @return 供应商图片 URL
     */
    private String callDesignGateway(AiImageDrawCommand command, AiModelDTO model) {
        int[] pixels = AiModelSceneCapability.ratioPixels(command.getScene(), command.getRatio());
        String size = pixels == null ? null : pixels[0] + "x" + pixels[1];
        List<String> imageUrls = command.getImageUrls();
        if (imageUrls == null || imageUrls.isEmpty()) {
            return imageGateway.generate(command.getUserPrompt(), model.getModelCode(), size);
        }
        return imageGateway.edit(command.getUserPrompt(), imageUrls.get(0), model.getModelCode(), size);
    }

    /**
     * 幂等命中的结果
     *
     * @param accountId 账号 ID
     * @param req       绘制请求
     * @param task      既有任务
     * @return 生图结果
     */
    private AiImageDesignResult idempotentDesignResult(Long accountId, AiImageDrawRequest req, AiTaskDTO task) {
        if (task.getStatus() == AiEnum.TaskStatus.SUCCESS
                && task.getOssUrls() != null && !task.getOssUrls().isEmpty()) {
            String imageUrl = task.getOssUrls().get(0);
            AiImageMeta meta = designImageMeta(task.getTaskNo(), imageUrl);
            return new AiImageDesignResult(task.getTaskNo(), task.getStatus(), imageUrl,
                    meta == null ? null : meta.getWidth(), meta == null ? null : meta.getHeight(),
                    designAlt(req.getUserPrompt()), task.getCost(),
                    walletApi.computingBalance(accountId), null);
        }
        return new AiImageDesignResult(task.getTaskNo(), task.getStatus(), null, null, null,
                null, task.getCost(), walletApi.computingBalance(accountId), "请勿重复提交");
    }

    /**
     * 读取平台存储图片元信息
     *
     * @param taskNo   任务号
     * @param imageUrl 平台图片地址
     * @return 元信息, 读取失败返回 null
     */
    private AiImageMeta designImageMeta(String taskNo, String imageUrl) {
        try {
            return imageMetaApi.query(imageUrl, false);
        } catch (Exception e) {
            log.warn("图片设计元信息读取失败 taskNo={}, {}", taskNo, e.getMessage());
            return null;
        }
    }

    /**
     * 图片设计替代文本
     *
     * @param prompt 用户描述
     * @return 截断后的替代文本
     */
    private static String designAlt(String prompt) {
        return StrUtil.maxLength(prompt, DESIGN_ALT_MAX_LENGTH);
    }

    /**
     * 图片设计失败结果
     *
     * @param accountId 账号 ID
     * @param taskNo    任务号
     * @param quote     定价快照
     * @param message   失败提示
     * @return 失败结果
     */
    private AiImageDesignResult failedDesignResult(Long accountId, String taskNo, AiImagePrice quote,
                                                   String message) {
        return new AiImageDesignResult(taskNo, AiEnum.TaskStatus.FAILED, null, null, null,
                null, quote.getRevenue(), walletApi.computingBalance(accountId), message);
    }

    /**
     * 图片设计终态日志（落库失败不影响主流程）
     *
     * @param context  日志上下文
     * @param status   日志状态
     * @param startMs  请求开始时间
     * @param errorMsg 失败原因
     */
    private void recordDesignFinal(AiTaskCallLogContext context, AiEnum.TaskCallLogStatus status,
                                   long startMs, String errorMsg) {
        try {
            callLogDomain.recordFinal(context, status, 1, System.currentTimeMillis() - startMs, errorMsg);
        } catch (Exception e) {
            log.warn("图片设计调用日志落库失败 taskNo={}, {}", context.getTaskNo(), e.getMessage());
        }
    }

    /**
     * 图片设计失败提示
     *
     * @param detail   原始提示
     * @param refunded 是否已返还算力
     * @return 带返还口径的提示
     */
    private static String designFailMessage(String detail, boolean refunded) {
        String message = StrUtil.blankToDefault(detail, "图片生成失败");
        return message + (refunded ? "，算力已退回" : "，算力未退回");
    }

    /**
     * 装配绘制指令并完成场景校验、取价与余额校验
     *
     * @param accountId 账号 ID
     * @param req       发起请求
     * @return 绘制指令与定价快照
     */
    private PreparedDraw prepareDraw(Long accountId, AiImageDrawRequest req) {
        AiModelSceneDTO sceneConfig =
                modelConfigApi.requireImageScene(req.getModelId(), req.getScene().name());
        AiImageSceneStrategy strategy = strategyFactory.get(req.getScene());
        AiImageDrawCommand command = applySceneDefaults(strategy.build(req), sceneConfig);
        validateSceneConfig(command, sceneConfig);
        if (command.getScene() == AiEnum.ModelSceneCode.IMAGE_DESIGN) {
            validateImageUrls(command.getImageUrls());
        }
        validateImageMeta(command, sceneConfig);
        AiImagePrice quote = quote(command);
        ThrowsException.isFalse(quote.positive(), BaseErrorCode.PARAM.getCode(), "生图单价未配置或出图张数为0");

        // TODO 商品图有效性校验(格式 jpg/png/webp、大小与分辨率下限): 上传走平台通用通道, 此处暂只校验非空
        ThrowsException.isTrue(walletApi.computingBalance(accountId) < quote.getRevenue(),
                FinanceErrorCode.COMPUTING_BALANCE_NOT_ENOUGH);
        return new PreparedDraw(command, quote);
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
     * @param config   模型场景配置
     * @return 补齐默认值后的绘图指令
     */
    private static AiImageDrawCommand applySceneDefaults(AiImageDrawCommand command,
                                                         AiModelSceneDTO config) {
        Boolean people = command.getPeople();
        if (command.getScene() == AiEnum.ModelSceneCode.SCENE && people == null) {
            people = extPeopleEnabled(config.getExt());
        }
        String ratio = command.getRatio();
        if (StrUtil.isBlank(ratio) && config.getRatios() != null && !config.getRatios().isEmpty()) {
            ratio = config.getRatios().get(0);
        }
        return new AiImageDrawCommand(command.getModelId(), command.getScene(), command.getImageUrls(),
                command.getUserPrompt(), command.getLen(), ratio, people,
                command.getUserInput(), command.getBackground(), command.getSpuId());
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
     * 校验参考图地址为公网可访问形态
     *
     * @param imageUrls 参考图地址列表
     */
    private static void validateImageUrls(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return;
        }
        for (String imageUrl : imageUrls) {
            AiImageUrlValidator.validate(imageUrl);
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
                                   AiModelSceneDTO config) {
        List<String> imageUrls = command.getImageUrls();
        if (imageUrls == null || imageUrls.isEmpty()) {
            return;
        }
        Integer sizeLimitKb = config.getInputImageSizeMaxKb();
        int minWidth = config.getInputImageWidthMin() == null
                ? AiModelSceneCapability.IMAGE_PIXEL_MIN : config.getInputImageWidthMin();
        int maxWidth = config.getInputImageWidthMax() == null
                ? AiModelSceneCapability.IMAGE_PIXEL_MAX : config.getInputImageWidthMax();
        int minHeight = config.getInputImageHeightMin() == null
                ? AiModelSceneCapability.IMAGE_PIXEL_MIN : config.getInputImageHeightMin();
        int maxHeight = config.getInputImageHeightMax() == null
                ? AiModelSceneCapability.IMAGE_PIXEL_MAX : config.getInputImageHeightMax();
        int ratioMax = config.getInputImageRatioMax() == null
                ? AiModelSceneCapability.IMAGE_RATIO_MAX : config.getInputImageRatioMax();
        List<String> formats = config.getSupportedFormats();
        boolean followRedirects = command.getScene() != AiEnum.ModelSceneCode.IMAGE_DESIGN;
        for (String imageUrl : imageUrls) {
            AiImageMeta meta = imageMetaApi.query(imageUrl, followRedirects);
            if (meta == null) {
                log.warn("输入图元信息取不到, 拒绝生成 url={}", imageUrl);
                ThrowsException.exception(BaseErrorCode.PARAM.getCode(), "输入图元信息读取失败, 请检查图片地址");
            }
            ThrowsException.isTrue(sizeLimitKb != null && meta.getSizeBytes() != null
                    && meta.getSizeBytes() > sizeLimitKb * BYTES_PER_KB, BaseErrorCode.PARAM.getCode(), "输入图大小超过模型场景限制");
            if (formats != null && !formats.isEmpty()) {
                String format = StrUtil.isBlank(meta.getFormat()) ? formatOf(imageUrl) : meta.getFormat();
                ThrowsException.isTrue(format != null && formats.stream().noneMatch(item -> item.equalsIgnoreCase(format)), BaseErrorCode.PARAM.getCode(), "输入图格式不在模型场景支持范围");
            }
            ThrowsException.isTrue(meta.getWidth() != null && meta.getHeight() != null
                    && (meta.getWidth() < minWidth || meta.getHeight() < minHeight
                    || meta.getWidth() > maxWidth || meta.getHeight() > maxHeight), BaseErrorCode.PARAM.getCode(), "输入图分辨率不在模型场景支持范围");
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
                                            AiModelSceneDTO config) {
        ThrowsException.isTrue(config.getInputImageCount() != null && command.getImageUrls() != null
                && command.getImageUrls().size() > config.getInputImageCount(), BaseErrorCode.PARAM.getCode(), "商品图数量超过模型场景限制");
        String description = descriptionOf(command);
        ThrowsException.isTrue(config.getDescriptionLimit() != null && description != null
                && description.length() > config.getDescriptionLimit(), BaseErrorCode.PARAM.getCode(), "描述文案超过模型场景限制");
        if (command.getRatio() != null) {
            ThrowsException.isTrue(config.getRatios() == null || config.getRatios().isEmpty(), BaseErrorCode.PARAM.getCode(), "该场景不支持出图比例");
            ThrowsException.isFalse(config.getRatios().contains(command.getRatio()), BaseErrorCode.PARAM.getCode(), "出图比例不在模型场景支持范围");
        }
        ThrowsException.isTrue(config.getOutputCountMin() != null
                && AiImagePricingRule.quantity(command) < config.getOutputCountMin(), BaseErrorCode.PARAM.getCode(), "输出数量低于模型场景限制");
        ThrowsException.isTrue(config.getOutputCountLimit() != null
                && AiImagePricingRule.quantity(command) > config.getOutputCountLimit(), BaseErrorCode.PARAM.getCode(), "输出数量超过模型场景限制");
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
            case SCENE, DETAIL_PAGE_SET, IMAGE_DESIGN -> command.getUserPrompt();
            case MAIN_IMAGE_SET -> command.getUserInput();
            case WHITE_BG -> command.getBackground() == null ? null : command.getBackground().getPrompt();
            case VIDEO_GENERATE -> throw new IllegalStateException("生图链路不支持视频场景");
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
                                           AiModelSceneDTO config) {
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
        ThrowsException.isTrue(min != null && value < min, BaseErrorCode.PARAM.getCode(), label + "低于模型场景限制");
        ThrowsException.isTrue(max != null && value > max, BaseErrorCode.PARAM.getCode(), label + "超过模型场景限制");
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
        ThrowsException.isTrue(longSide > shortSide * ratioMax, BaseErrorCode.PARAM.getCode(), message);
    }

    /**
     * 推进未完成任务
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
            result = providerApi.query(AiEnum.ModelSceneCode.valueOf(task.getScene()), task.getProviderTaskId());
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
                // 供应商已成功出图, 转存未成不属生图失败: 置失败并告警, 不返还算力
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
            // 并发下已被其它轮次置成功, 视为完成但不重复发送完成事件
            log.warn("生图转存落库未命中 taskNo={}", task.getTaskNo());
            return true;
        }
        log.info("生图转存完成 taskNo={} count={}", task.getTaskNo(), ossUrls.size());
        // 转存完成即成功终态: 旁路投递跑马灯完成事件, 投递失败不回滚任务
        eventApi.publishFinish(new AiTaskFinishEvent(task.getTaskNo(), task.getAccountId(), task.getScene(),
                ossUrls.size(), spuIdOf(task), LocalDateTime.now(), null, null));
        return true;
    }

    /**
     * 从任务请求快照解析关联商品
     *
     * @param task 生图任务
     * @return 商品主键, 未携带或解析失败返回 null
     */
    private static Long spuIdOf(AiTaskDTO task) {
        if (StrUtil.isBlank(task.getRequestParams())) {
            return null;
        }
        try {
            AiImageDrawCommand command = JSONUtil.toBean(task.getRequestParams(), AiImageDrawCommand.class);
            return command == null ? null : command.getSpuId();
        } catch (Exception e) {
            log.warn("生图任务请求快照解析失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
            return null;
        }
    }

    /**
     * 产出张数不足提示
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
     * 超时收尾: 置失败 + 返还算力(仅一次) + 落超时日志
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
     * @param accountId 账号 ID
     * @param req       发起请求
     * @param e         拦截异常
     */
    private void recordIntercept(Long accountId, AiImageDrawRequest req, RuntimeException e) {
        try {
            AiEnum.ModelSceneCode scene = req.getScene();
            AiTaskCallLogContext context = new AiTaskCallLogContext(BIZ_TYPE, accountId, null,
                    scene != null ? scene.name() : null, scene != null ? scene.getValue() : null,
                    modelName(req.getModelId()), 0L, 0L, null, null,
                    interceptSummary(req), errorCode(e));
            callLogDomain.recordRejected(context, e.getMessage());
        } catch (Exception ex) {
            log.warn("生图拦截日志落库失败 accountId={}, {}", accountId, ex.getMessage());
        }
    }

    /**
     * 取异常码文本, 兼容平台/业务两类异常
     *
     * @param e 异常
     * @return 错误码文本
     */
    private static String errorCode(RuntimeException e) {
        if (e instanceof PlatformException platform) {
            return platform.getCode();
        }
        if (e instanceof BusinessException business) {
            return String.valueOf(business.getCode());
        }
        return null;
    }

    /**
     * 拦截场景的输入摘要(场景展示名 + 描述截断)
     *
     * @param req 发起请求
     * @return 摘要文本
     */
    private static String interceptSummary(AiImageDrawRequest req) {
        AiEnum.ModelSceneCode scene = req.getScene();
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
     * @param batchNo   批次号
     * @return 任务实体
     */
    private AiTaskDTO buildTask(Long accountId, String taskNo, AiImageDrawRequest req,
                               AiImageDrawCommand command, AiImagePrice quote, String batchNo) {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(taskNo);
        task.setBatchNo(batchNo);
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
    private static AiEnum.ModelSceneCode sceneOf(String sceneCode) {
        if (StrUtil.isBlank(sceneCode)) {
            return null;
        }
        for (AiEnum.ModelSceneCode it : AiEnum.ModelSceneCode.values()) {
            if (it.getModelType() == AiEnum.ModelType.IMAGE && it.name().equals(sceneCode)) {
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
        AiEnum.ModelSceneCode scene = sceneOf(sceneCode);
        return scene != null ? scene.getValue() : sceneCode;
    }

    /**
     * 通过校验的绘制指令与定价快照
     *
     * @param command 绘制指令
     * @param quote   定价快照
     */
    private record PreparedDraw(AiImageDrawCommand command, AiImagePrice quote) {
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
