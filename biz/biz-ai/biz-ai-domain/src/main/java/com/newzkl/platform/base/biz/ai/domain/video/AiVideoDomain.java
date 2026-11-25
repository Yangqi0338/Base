package com.newzkl.platform.base.biz.ai.domain.video;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiGenerateEventApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoStorageApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.MaterialImportApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.PlatformFileApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuOwnershipApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogContext;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogDomain;
import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.biz.ai.model.event.AiGenerateEvent;
import com.newzkl.platform.base.biz.ai.model.event.AiTaskFinishEvent;
import com.newzkl.platform.base.biz.ai.model.task.*;
import com.newzkl.platform.base.biz.ai.model.video.*;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCapability;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.biz.ai.model.storage.PlatformFileMeta;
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
import java.util.Locale;
import java.util.Objects;

/**
 * 视频生成任务领域服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AiVideoDomain {

    /**
     * 水印提交中哨兵
     * @ext 提交结果返回前以该值占位, 超时后按未提交回收重试
     */
    private static final String WATERMARK_SUBMITTING = "SUBMITTING";

    /**
     * 水印提交哨兵超时毫秒数
     */
    private static final long WATERMARK_SUBMIT_TIMEOUT_MILLIS = 15 * 60 * 1000L;

    /**
     * 水印自动重试上限
     */
    private static final int WATERMARK_MAX_ATTEMPTS = 3;

    /**
     * 水印失败重试退避分钟数
     */
    private static final long WATERMARK_RETRY_MINUTES = 5L;

    /**
     * 人工核对任务重扫间隔分钟数
     */
    private static final long REVIEW_DELAY_MINUTES = 15L;

    /**
     * 生成硬截止时长(小时)
     */
    private static final long HARD_DEADLINE_HOURS = 48L;

    /**
     * 排队等待重试硬截止时长(小时)
     */
    private static final long QUEUE_DEADLINE_HOURS = 2L;

    /**
     * 人工核对临期抢救窗口(小时)
     */
    private static final long RESCUE_WINDOW_HOURS = 2L;

    /**
     * 异常退避秒数
     */
    private static final long RETRY_BACKOFF_SECONDS = 120L;

    /**
     * 最小轮询间隔(秒)
     */
    private static final long MIN_POLL_SECONDS = 30L;

    /**
     * 提交结果落库最大尝试次数
     */
    private static final int PERSIST_MAX_ATTEMPTS = 3;

    /**
     * 供应商队列满后的重试间隔秒数
     */
    private static final long QUEUE_RETRY_SECONDS = 60L;

    private static final String MESSAGE_UNKNOWN = "供应商受理状态暂无法确认，请联系客服核对，平台不会重复提交";
    private static final String MESSAGE_SUBMIT_FAILED = "视频生成提交失败，算力已退回";
    private static final String MESSAGE_QUEUED = "当前视频生成任务较多，已加入排队，稍后自动提交，请勿重复提交";
    private static final String MESSAGE_QUEUE_TIMEOUT = "视频生成排队超时，算力已退回";
    private static final String MESSAGE_BATCH_QUEUED = "视频任务已创建，等待自动提交";
    private static final String MESSAGE_BATCH_CREATE_FAILED = "视频任务创建失败，请稍后重试";

    /**
     * AI 视频固定时长(毫秒)
     * @ext TODO 供应商当前固定返回 15 秒, 待其返回真实时长后改为解析结果
     */
    private static final int AI_VIDEO_DURATION_MS = 15_000;

    /**
     * AI 视频固定时长(秒)
     */
    private static final int AI_VIDEO_DURATION_SECONDS = AI_VIDEO_DURATION_MS / 1000;

    /**
     * 输入摘要长度上限
     */
    private static final int SUMMARY_MAX_LENGTH = 200;

    /**
     * 干预提示词长度上限
     */
    private static final int PROMPT_MAX_LENGTH = 3000;

    /**
     * 首帧广告图大小默认上限(KB)
     */
    private static final int DEFAULT_INPUT_IMAGE_SIZE_MAX_KB = 10 * 1024;

    /**
     * 首帧广告图允许的格式
     */
    private static final List<String> IMAGE_FORMATS =
            List.of("image/jpeg", "image/png", "image/webp", "jpg", "jpeg", "png", "webp");

    private final AiTaskRepository taskRepository;
    private final AiVideoSettlementDomain settlement;
    private final AiVideoProviderApi providerApi;
    private final AiVideoStorageApi storageApi;
    private final AiModelConfigApi modelConfigApi;
    private final AiMediaPriceDomain mediaPriceDomain;
    private final PlatformFileApi platformFileApi;
    private final AiTaskCallLogDomain callLogDomain;
    private final AiWalletApi walletApi;
    private final AiGenerateEventApi eventApi;
    private final SpuOwnershipApi spuOwnershipApi;
    private final MaterialImportApi materialImportApi;

    /**
     * 查视频生成钱包概览
     *
     * @param accountId 账号 ID
     * @return 算力余额与各分辨率档单价
     */
    public AiVideoWalletRes wallet(Long accountId) {
        return new AiVideoWalletRes(walletApi.computingBalance(accountId),
                unitPrice(AiEnum.MediaPriceCode.VIDEO_720P),
                unitPrice(AiEnum.MediaPriceCode.VIDEO_1080P));
    }

    /**
     * 取某价格档的单价
     *
     * @param code 价格档位
     * @return 单条售价(算力), 未配置返回 0
     */
    private Long unitPrice(AiEnum.MediaPriceCode code) {
        AiMediaPriceDTO price = mediaPriceDomain.query(code);
        return price == null || price.getUnitPrice() == null ? 0L : price.getUnitPrice();
    }

    /**
     * 查视频页可用模型与场景配置
     *
     * @return 可用模型列表, 无可用模型返回空列表
     */
    public List<AiModelConfigRes> availableModels() {
        return modelConfigApi.availableModels(AiEnum.ModelType.VIDEO);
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
     * 创建视频任务
     *
     * @param accountId 当前账号
     * @param req 生成参数
     * @param config 运行参数
     * @return 创建结果
     */
    public AiVideoGenerateRes create(Long accountId, AiVideoGenerateReq req, AiVideoRuntimeConfigDTO config) {
        AiTaskDTO existing = taskRepository.getByIdempotentKey(
                AiEnum.TaskBizType.VIDEO, accountId, req.getIdempotentKey());
        if (existing != null) {
            requireSameRequest(existing, req);
            return result(existing, "请勿重复提交");
        }
        PreparedVideoCreate prepared;
        try {
            prepared = prepareCreate(req);
            requireOwnedSpu(accountId, req.getSpuId());
        } catch (PlatformException e) {
            // 未触达供应商即被拦下: 落一条 0 成本 0 营收日志, 异常照常抛给调用方
            recordCreateRejected(accountId, req, e.getCode(), e.getMessage());
            throw e;
        } catch (BusinessException e) {
            // 未触达供应商即被拦下: 落一条 0 成本 0 营收日志, 异常照常抛给调用方
            recordCreateRejected(accountId, req, String.valueOf(e.getCode()), e.getMessage());
            throw e;
        }
        return createPrepared(accountId, req, prepared, null, config);
    }

    /**
     * 批量创建视频任务
     *
     * <p>先统一校验全部任务参数与总消耗, 余额不足整体拒绝; 通过后逐任务独立落库扣费,
     * 单个任务异常不阻断后续任务, 全部任务交由轮询提交供应商</p>
     *
     * @param accountId 当前账号
     * @param req       批量生成参数
     * @param config    运行参数
     * @return 批次号与逐任务创建结果
     */
    public AiVideoBatchGenerateRes createBatch(Long accountId, AiVideoBatchGenerateReq req,
                                               AiVideoRuntimeConfigDTO config) {
        List<AiVideoGenerateReq> items = req.getTasks();
        List<PreparedVideoCreate> prepared = new ArrayList<>(items.size());
        long totalCost = 0L;
        for (AiVideoGenerateReq item : items) {
            PreparedVideoCreate itemPrepared = prepareCreate(item);
            requireOwnedSpu(accountId, item.getSpuId());
            prepared.add(itemPrepared);
            totalCost += itemPrepared.cost();
        }
        ThrowsException.isTrue(totalCost > walletApi.computingBalance(accountId),
                FinanceErrorCode.COMPUTING_BALANCE_NOT_ENOUGH);
        String batchNo = String.valueOf(SnowflakeGenerator.getSnowflakeId());
        List<AiVideoGenerateRes> results = new ArrayList<>(items.size());
        for (int index = 0; index < items.size(); index++) {
            AiVideoGenerateReq item = items.get(index);
            PreparedVideoCreate itemPrepared = prepared.get(index);
            try {
                results.add(createPrepared(accountId, item, itemPrepared, batchNo, config));
            } catch (BusinessException exception) {
                log.warn("批量视频任务创建未通过 batchNo={} index={} reason={}",
                        batchNo, index, exception.getMessage());
                results.add(failedResult(itemPrepared.cost(), exception.getMessage()));
            } catch (RuntimeException exception) {
                log.error("批量视频任务创建异常 batchNo={} index={} idempotentKey={}",
                        batchNo, index, item.getIdempotentKey(), exception);
                results.add(failedResult(itemPrepared.cost(), MESSAGE_BATCH_CREATE_FAILED));
            }
        }
        return new AiVideoBatchGenerateRes(batchNo, totalCost, results);
    }

    /**
     * 按预检结果创建单个视频任务
     *
     * @param accountId 当前账号
     * @param req       生成参数
     * @param prepared  已校验参数与定价快照
     * @param batchNo   批量入口批次号, 单任务入口为空
     * @param config    运行参数
     * @return 创建结果
     */
    private AiVideoGenerateRes createPrepared(Long accountId, AiVideoGenerateReq req, PreparedVideoCreate prepared,
                                              String batchNo, AiVideoRuntimeConfigDTO config) {
        AiModelSceneDTO scene = prepared.scene();
        String ratio = prepared.ratio();
        String resolution = prepared.resolution();
        Long cost = prepared.cost();
        Long modelCost = prepared.modelCost();
        boolean batchRequest = batchNo != null;
        String taskBatchNo = batchRequest ? batchNo : String.valueOf(SnowflakeGenerator.getSnowflakeId());
        AiVideoSubmitCommand command = new AiVideoSubmitCommand();
        command.setImageUrl(req.getImageUrl());
        command.setPrompt(req.getPrompt());
        command.setLanguage(AiModelSceneCapability.LANGUAGE_DEFAULT);
        command.setArea(AiModelSceneCapability.AREA_DEFAULT);
        command.setRatio(ratio);
        command.setResolution(resolution);
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        task.setBatchNo(taskBatchNo);
        task.setBizType(AiEnum.TaskBizType.VIDEO);
        task.setAccountId(accountId);
        task.setModelId(req.getModelId());
        task.setScene(scene.getSceneCode());
        task.setStatus(AiEnum.TaskStatus.PENDING);
        task.setVideoVersion(0L);
        task.setCost(cost);
        task.setModelCost(modelCost);
        task.setQuantity(1);
        task.setAttemptCount(0);
        task.setIdempotentKey(req.getIdempotentKey());
        task.setRequestParams(JSONUtil.toJsonStr(req));
        task.setVideoSubmitParams(JSONUtil.toJsonStr(command));
        task.setNextActionAt(LocalDateTime.now());
        AiTaskDTO reserved = settlement.reserve(task, config);
        if (!task.getTaskNo().equals(reserved.getTaskNo())) {
            requireSameRequest(reserved, req);
            return result(reserved, "请勿重复提交");
        }
        // 任务已落库即视为一次调用(后续失败/超期仍计入), 供 BI 统计
        eventApi.publish(new AiGenerateEvent(task.getBizType(), task.getTaskNo(), accountId, task.getModelId(),
                task.getScene(), task.getQuantity(), LocalDateTime.now()));
        if (batchRequest) {
            return enqueueForSubmit(task);
        }
        if (taskRepository.existsQueuedVideo()) {
            // 已有排队任务时新任务排在队尾, 避免插到等待重试的任务之前
            return queueForRetry(task, AiEnum.TaskStatus.PENDING);
        }
        return submit(task, command, config).response();
    }

    /**
     * 批量任务进入待提交队列
     *
     * @param task 已落库任务
     * @return 待生成结果
     */
    private AiVideoGenerateRes enqueueForSubmit(AiTaskDTO task) {
        LocalDateTime now = LocalDateTime.now();
        task.setStatus(AiEnum.TaskStatus.PENDING);
        task.setNextActionAt(now);
        task.setHardDeadline(now.plusHours(QUEUE_DEADLINE_HOURS));
        settlement.update(task, AiEnum.TaskStatus.PENDING);
        return result(task, MESSAGE_BATCH_QUEUED);
    }

    /**
     * 构造单任务创建失败结果
     *
     * @param cost    任务应付消耗
     * @param message 失败提示
     * @return 失败结果
     */
    private static AiVideoGenerateRes failedResult(Long cost, String message) {
        AiVideoGenerateRes result = new AiVideoGenerateRes();
        result.setStatus(AiEnum.TaskStatus.FAILED);
        result.setCost(cost);
        result.setMessage(StrUtil.isBlank(message) ? MESSAGE_BATCH_CREATE_FAILED : message);
        return result;
    }

    /**
     * 校验请求携带的商品归属
     *
     * @param accountId 当前账号
     * @param spuId     商品主键, 可空
     */
    private void requireOwnedSpu(Long accountId, Long spuId) {
        if (spuId != null) {
            spuOwnershipApi.requireOwned(accountId, spuId);
        }
    }

    /**
     * 校验生成参数并按分辨率取价
     *
     * @param req 生成参数
     * @return 场景配置、比例、分辨率与定价快照
     */
    private PreparedVideoCreate prepareCreate(AiVideoGenerateReq req) {
        AiModelSceneDTO scene = modelConfigApi.requireVideoScene(req.getModelId());
        String ratio = req.getRatio();
        ThrowsException.isTrue(scene.getRatios() == null || scene.getRatios().isEmpty()
                || !scene.getRatios().contains(ratio), BaseErrorCode.PARAM.getCode(), "视频比例不在模型场景支持范围");
        String resolution = req.getResolution();
        ThrowsException.isTrue(scene.getResolutions() == null || scene.getResolutions().isEmpty()
                || !scene.getResolutions().contains(resolution), BaseErrorCode.PARAM.getCode(), "视频分辨率不在模型场景支持范围");
        ThrowsException.isTrue(StrUtil.isNotBlank(req.getPrompt())
                && req.getPrompt().length() > Math.min(PROMPT_MAX_LENGTH, scene.getDescriptionLimit() == null
                ? PROMPT_MAX_LENGTH : scene.getDescriptionLimit()), BaseErrorCode.PARAM.getCode(), "干预提示词长度超出限制");
        ThrowsException.isTrue(req.getImageUrl() == null || !req.getImageUrl().startsWith("https://"),
                BaseErrorCode.PARAM.getCode(), "首帧广告图必须使用平台 HTTPS 地址");
        PlatformFileMeta meta = platformFileApi.verify(req.getImageUrl());
        long maximum = (scene.getInputImageSizeMaxKb() == null
                ? DEFAULT_INPUT_IMAGE_SIZE_MAX_KB : scene.getInputImageSizeMaxKb()) * 1024L;
        ThrowsException.isTrue(meta == null || meta.getSizeBytes() == null || meta.getSizeBytes() <= 0
                || meta.getSizeBytes() > maximum, BaseErrorCode.PARAM.getCode(), "首帧广告图大小不符合要求");
        String format = meta.getFormat() == null ? "" : meta.getFormat().toLowerCase(Locale.ROOT);
        ThrowsException.isFalse(IMAGE_FORMATS.contains(format), BaseErrorCode.PARAM.getCode(), "首帧广告图格式不符合要求");
        AiMediaPriceDTO configured = mediaPriceDomain.requireConfigured(AiVideoPricingRule.code(resolution));
        // 视频按个计价: 单个任务产出 1 条视频, 定价即该档单价, 不随时长换算
        Long cost = configured.getUnitPrice();
        ThrowsException.isTrue(cost == null || cost <= 0, BaseErrorCode.PARAM.getCode(), "视频价格配置无效");
        return new PreparedVideoCreate(scene, ratio, resolution, cost, configured.getModelCost());
    }

    private SubmitOutcome submit(AiTaskDTO task, AiVideoSubmitCommand command, AiVideoRuntimeConfigDTO config) {
        if (task.getStatus() != AiEnum.TaskStatus.PENDING) {
            return new SubmitOutcome(result(task, "任务正在处理中，请勿重复提交"), false);
        }
        int attempt = (task.getAttemptCount() == null ? 0 : task.getAttemptCount()) + 1;
        if (expired(task)) {
            return new SubmitOutcome(abandonQueued(task), false);
        }
        LocalDateTime submittedAt = LocalDateTime.now();
        task.setStatus(AiEnum.TaskStatus.SUBMITTING);
        task.setAttemptCount(attempt);
        task.setProviderSubmittedAt(submittedAt);
        if (task.getHardDeadline() == null) {
            task.setHardDeadline(submittedAt.plusHours(QUEUE_DEADLINE_HOURS));
        }
        task.setNextActionAt(submittedAt.plusSeconds(config.getLeaseSeconds()));
        if (!settlement.update(task, AiEnum.TaskStatus.PENDING)) {
            return new SubmitOutcome(result(task, "任务正在处理中，请勿重复提交"), false);
        }
        AiVideoProviderResultDTO submitted;
        try {
            submitted = providerApi.submitOnce(command);
        } catch (RuntimeException exception) {
            submitted = new AiVideoProviderResultDTO();
            submitted.setErrorCode("SUBMIT_ACCEPTANCE_UNKNOWN");
            log.error("视频提交受理待核对 taskNo={}", task.getTaskNo());
        }
        if (submitted.isRetryable()) {
            log.info("视频生成供应商队列已满, 任务排队重试 taskNo={} attempt={}", task.getTaskNo(), attempt);
            return new SubmitOutcome(queueForRetry(task, AiEnum.TaskStatus.SUBMITTING), true);
        }
        if (submitted.isRejected()) {
            task.setErrorMsg(submitted.getErrorCode());
            if (settlement.failAndRefund(task)) {
                publishBatchFinishIfComplete(task);
            }
            recordAttempt(taskContext(task, submitted.getErrorCode()), attemptOf(task),
                    elapsedMs(task.getProviderSubmittedAt()), MESSAGE_SUBMIT_FAILED);
            return new SubmitOutcome(result(task, MESSAGE_SUBMIT_FAILED), false);
        }
        if (!submitted.isAccepted() || submitted.getProviderTaskId() == null) {
            task.setStatus(AiEnum.TaskStatus.ACCEPTANCE_UNKNOWN);
            task.setErrorMsg(submitted.getErrorCode());
            settlement.update(task, AiEnum.TaskStatus.SUBMITTING);
            recordAttempt(taskContext(task, submitted.getErrorCode()), attemptOf(task),
                    elapsedMs(task.getProviderSubmittedAt()), MESSAGE_UNKNOWN);
            return new SubmitOutcome(result(task, MESSAGE_UNKNOWN), false);
        }
        task.setProviderTaskId(submitted.getProviderTaskId());
        task.setProviderTraceId(submitted.getTraceId());
        task.setStatus(AiEnum.TaskStatus.GENERATING);
        task.setHardDeadline(LocalDateTime.now().plusHours(HARD_DEADLINE_HOURS));
        task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getPollSeconds()));
        boolean saved = false;
        for (int persistAttempt = 0; persistAttempt < PERSIST_MAX_ATTEMPTS && !saved; persistAttempt++) {
            try {
                saved = settlement.update(task, AiEnum.TaskStatus.SUBMITTING);
            } catch (RuntimeException exception) {
                log.error("视频已受理但记录失败 taskNo={} providerTaskId={} traceId={}",
                        task.getTaskNo(), task.getProviderTaskId(), task.getProviderTraceId());
            }
        }
        if (!saved) {
            log.error("视频已受理需要人工核对 taskNo={} providerTaskId={} traceId={}",
                    task.getTaskNo(), task.getProviderTaskId(), task.getProviderTraceId());
        }
        return new SubmitOutcome(result(task, null), false);
    }

    /**
     * 进入排队等待重试
     *
     * @param task 待排队任务
     * @param expected 更新前状态
     * @return 排队结果
     */
    private AiVideoGenerateRes queueForRetry(AiTaskDTO task, AiEnum.TaskStatus expected) {
        LocalDateTime now = LocalDateTime.now();
        task.setStatus(AiEnum.TaskStatus.PENDING);
        task.setNextActionAt(now.plusSeconds(QUEUE_RETRY_SECONDS));
        if (task.getHardDeadline() == null) {
            task.setHardDeadline(now.plusHours(QUEUE_DEADLINE_HOURS));
        }
        settlement.update(task, expected);
        return result(task, MESSAGE_QUEUED);
    }

    /**
     * 排队超期置失败并退款
     *
     * @param task 排队超期任务
     * @return 失败结果
     */
    private AiVideoGenerateRes abandonQueued(AiTaskDTO task) {
        task.setErrorMsg(MESSAGE_QUEUE_TIMEOUT);
        if (settlement.failAndRefund(task)) {
            recordFinal(task, AiEnum.TaskCallLogStatus.TIMEOUT, MESSAGE_QUEUE_TIMEOUT);
            publishBatchFinishIfComplete(task);
        }
        return result(task, MESSAGE_QUEUE_TIMEOUT);
    }

    /**
     * 提交结果与排队标记
     *
     * @param response 接口响应
     * @param queueFull 是否因供应商队列满进入等待
     */
    private record SubmitOutcome(AiVideoGenerateRes response, boolean queueFull) {
    }

    /**
     * 推进一条视频任务
     * @param task 待推进任务
     * @param config 运行参数
     * @return 是否进入终态或转存阶段
     */
    public boolean advanceTask(AiTaskDTO task, AiVideoRuntimeConfigDTO config) {
        if (task.getStatus() == AiEnum.TaskStatus.ACCEPTANCE_UNKNOWN) {
            return false;
        }
        AiEnum.TaskStatus expected = task.getStatus();
        if (task.getHardDeadline() != null
                && task.getHardDeadline().isBefore(LocalDateTime.now().plusHours(RESCUE_WINDOW_HOURS))) {
            log.warn("视频任务进入临期抢救窗口 taskNo={} status={}", task.getTaskNo(), expected);
        }
        task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getLeaseSeconds()));
        if (!settlement.update(task, expected)) {
            return false;
        }
        if (task.getStatus() == AiEnum.TaskStatus.GENERATING) {
            AiVideoProviderResultDTO result = providerApi.query(task.getProviderTaskId());
            task.setProviderStatus(result.getStatus() == null ? null : result.getStatus().getCode());
            if (result.getStatus() == AiEnum.VideoDrawStatus.SUCCESS) {
                task.setProviderUrls(result.getResults() == null ? List.of() : result.getResults().stream()
                        .map(AiVideoResultDTO::getProviderVideoUrl).filter(Objects::nonNull).toList());
                task.setResultDetail(JSONUtil.toJsonStr(result.getResults()));
                boolean generated = settlement.recordGenerated(task);
                if (generated) {
                    recordFinal(task, AiEnum.TaskCallLogStatus.SUCCESS, null);
                }
                return generated;
            }
            if (result.getStatus() == AiEnum.VideoDrawStatus.FAILED) {
                task.setErrorMsg(result.getErrorCode());
                boolean refunded = settlement.failAndRefund(task);
                if (refunded) {
                    recordFinal(task, AiEnum.TaskCallLogStatus.FAILED, result.getErrorCode());
                    publishBatchFinishIfComplete(task);
                }
                return refunded;
            }
            if (task.getHardDeadline() != null && !task.getHardDeadline().isAfter(LocalDateTime.now())) {
                // 供应商始终未给终态: 不属明确失败, 不自动退款, 转人工核对;
                // 留在待核对状态仍会被扫描, 供应商若补出结果可继续转存
                task.setStatus(AiEnum.TaskStatus.DELIVERY_REVIEW);
                task.setErrorMsg("视频生成超期未出图，请人工核对，不自动退款");
                task.setNextActionAt(LocalDateTime.now().plusMinutes(REVIEW_DELAY_MINUTES));
                settlement.update(task, expected);
                recordFinal(task, AiEnum.TaskCallLogStatus.TIMEOUT, task.getErrorMsg());
                log.error("视频生成超期未出图转人工核对 taskNo={}", task.getTaskNo());
                return true;
            }
            task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getPollSeconds()));
            settlement.update(task, AiEnum.TaskStatus.GENERATING);
        }
        if (task.getStatus() == AiEnum.TaskStatus.STORING || task.getStatus() == AiEnum.TaskStatus.DELIVERY_REVIEW) {
            try {
                return store(task, config, expected);
            } catch (RuntimeException exception) {
                if (task.getHardDeadline() != null && !task.getHardDeadline().isAfter(LocalDateTime.now())) {
                    task.setStatus(AiEnum.TaskStatus.DELIVERY_REVIEW);
                    task.setErrorMsg("视频转存期限已到，请人工核对，不自动退款");
                    task.setNextActionAt(LocalDateTime.now().plusMinutes(REVIEW_DELAY_MINUTES));
                    settlement.update(task, expected);
                    log.error("视频交付待核对 taskNo={}", task.getTaskNo());
                } else {
                    task.setNextActionAt(LocalDateTime.now().plusSeconds(Math.max(MIN_POLL_SECONDS, config.getPollSeconds())));
                    settlement.update(task, expected);
                    log.error("视频转存待重试 taskNo={}", task.getTaskNo());
                }
                return false;
            }
        }
        return false;
    }

    private boolean store(AiTaskDTO task, AiVideoRuntimeConfigDTO config, AiEnum.TaskStatus expected) {
        List<AiVideoResultDTO> source = resultsOf(task);
        if (source.isEmpty()) {
            refreshMissingResults(task, config, expected);
            return false;
        }
        List<AiVideoResultDTO> stored = new ArrayList<>();
        for (int resultIndex = 0; resultIndex < source.size(); resultIndex++) {
            AiVideoResultDTO item = source.get(resultIndex);
            if (item.getProviderVideoUrl() == null) {
                refreshMissingResults(task, config, expected);
                return false;
            }
            if (!ensureOriginalStored(task, config, expected, source, item, resultIndex)) {
                return false;
            }
            if (item.getWatermarkedVideoUrl() == null
                    && !ensureWatermarked(task, config, expected, source, item, resultIndex)) {
                return false;
            }
            stored.add(item);
        }
        task.setOssUrls(stored.stream().map(AiVideoResultDTO::getVideoUrl).toList());
        task.setResultDetail(JSONUtil.toJsonStr(stored));
        task.setStatus(AiEnum.TaskStatus.SUCCESS);
        task.setFinishTime(LocalDateTime.now());
        boolean saved = settlement.update(task, expected);
        if (saved) {
            importFirstResultBestEffort(task, stored);
            // 成功终态落库后按批次投递跑马灯完成事件, 投递失败不回滚任务
            publishBatchFinishIfComplete(task);
        }
        return saved;
    }

    /**
     * 批次全部终态后投递一条完成事件
     *
     * <p>仅 SUCCESS/FAILED 视为批次结束; 成功条数为 0 不投递;
     * 完成时间取批次内最大完成时间, 重复判定时事件内容保持一致</p>
     *
     * @param task 刚进入终态的任务
     */
    private void publishBatchFinishIfComplete(AiTaskDTO task) {
        try {
            String batchNo = task.getBatchNo();
            if (StrUtil.isBlank(batchNo)) {
                return;
            }
            List<AiTaskDTO> batchTasks = taskRepository.listByBatchNo(
                    task.getAccountId(), batchNo, AiEnum.TaskBizType.VIDEO);
            int successCount = 0;
            Long spuId = null;
            LocalDateTime finishTime = null;
            for (AiTaskDTO item : batchTasks) {
                AiEnum.TaskStatus status = item.getStatus();
                if (status != AiEnum.TaskStatus.SUCCESS && status != AiEnum.TaskStatus.FAILED) {
                    return;
                }
                if (status == AiEnum.TaskStatus.SUCCESS) {
                    successCount++;
                    if (spuId == null) {
                        spuId = spuIdOf(item);
                    }
                }
                if (item.getFinishTime() != null
                        && (finishTime == null || item.getFinishTime().isAfter(finishTime))) {
                    finishTime = item.getFinishTime();
                }
            }
            if (successCount <= 0) {
                return;
            }
            eventApi.publishFinish(new AiTaskFinishEvent(batchNo, task.getAccountId(), task.getScene(),
                    successCount, spuId, finishTime == null ? LocalDateTime.now() : finishTime, batchNo,
                    AI_VIDEO_DURATION_SECONDS));
        } catch (Exception e) {
            log.warn("视频批次完成事件投递失败 batchNo={}, {}", task.getBatchNo(), e.getMessage());
        }
    }

    /**
     * 转存首条原片为商品短视频素材, 失败只记日志不影响任务
     *
     * @param task   已完成任务
     * @param stored 已转存产物
     */
    private void importFirstResultBestEffort(AiTaskDTO task, List<AiVideoResultDTO> stored) {
        Long spuId = spuIdOf(task);
        if (spuId == null || stored.isEmpty()) {
            return;
        }
        String url = stored.get(0).getVideoUrl();
        if (StrUtil.isBlank(url)) {
            return;
        }
        try {
            AiVideoMaterialImportCommand command = new AiVideoMaterialImportCommand();
            command.setAccountId(task.getAccountId());
            command.setSpuId(spuId);
            command.setTaskNo(task.getTaskNo());
            command.setUrl(url);
            command.setDurationMs(AI_VIDEO_DURATION_MS);
            materialImportApi.importSpuVideo(command);
        } catch (Exception e) {
            log.error("AI视频转存素材库失败 taskNo={} spuId={} url={}, {}",
                    task.getTaskNo(), spuId, url, e.getMessage());
        }
    }

    /**
     * 从请求快照解析关联商品
     *
     * @param task 任务
     * @return 商品主键, 未携带或解析失败返回 null
     */
    private Long spuIdOf(AiTaskDTO task) {
        if (StrUtil.isBlank(task.getRequestParams())) {
            return null;
        }
        try {
            AiVideoGenerateReq req = JSONUtil.toBean(task.getRequestParams(), AiVideoGenerateReq.class);
            return req == null ? null : req.getSpuId();
        } catch (Exception e) {
            log.warn("视频任务请求快照解析失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
            return null;
        }
    }

    /**
     * 解析任务上的产物快照
     *
     * @param task 任务
     * @return 产物列表, 快照为空返回空列表
     */
    private static List<AiVideoResultDTO> resultsOf(AiTaskDTO task) {
        return task.getResultDetail() == null ? List.of()
                : JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class);
    }

    /**
     * 供应商结果缺失时回源刷新并留待下一轮
     *
     * @param task     任务
     * @param config   运行参数
     * @param expected 更新前的任务状态
     */
    private void refreshMissingResults(AiTaskDTO task, AiVideoRuntimeConfigDTO config, AiEnum.TaskStatus expected) {
        AiVideoProviderResultDTO refreshed = providerApi.query(task.getProviderTaskId());
        task.setResultDetail(JSONUtil.toJsonStr(refreshed.getResults()));
        task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getPollSeconds()));
        markExpiredMissingResult(task);
        settlement.update(task, expected);
    }

    /**
     * 转存供应商原片到我方存储
     *
     * @param task        任务
     * @param config      运行参数
     * @param expected    更新前的任务状态
     * @param source      产物快照
     * @param item        当前产物
     * @param resultIndex 产物序号
     * @return 是否可继续推进, false 表示本轮结束
     */
    private boolean ensureOriginalStored(AiTaskDTO task, AiVideoRuntimeConfigDTO config, AiEnum.TaskStatus expected,
                                         List<AiVideoResultDTO> source, AiVideoResultDTO item, int resultIndex) {
        if (item.getVideoUrl() != null) {
            return true;
        }
        AiVideoTransferCommand command = new AiVideoTransferCommand();
        command.setTaskNo(task.getTaskNo());
        command.setIndex(resultIndex);
        command.setSourceUrl(item.getProviderVideoUrl());
        AiVideoStoredFileDTO video = storageApi.transfer(command);
        item.setVideoKey(video.getKey());
        item.setVideoUrl(video.getUrl());
        item.setVideoSizeBytes(video.getSizeBytes());
        item.setVideoHash(video.getHash());
        task.setResultDetail(JSONUtil.toJsonStr(source));
        task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getLeaseSeconds()));
        return settlement.update(task, expected);
    }

    /**
     * 推进产物水印处理
     *
     * @param task        任务
     * @param config      运行参数
     * @param expected    更新前的任务状态
     * @param source      产物快照
     * @param item        当前产物
     * @param resultIndex 产物序号
     * @return 水印是否已完成且落库成功, false 表示本轮结束
     */
    private boolean ensureWatermarked(AiTaskDTO task, AiVideoRuntimeConfigDTO config, AiEnum.TaskStatus expected,
                                      List<AiVideoResultDTO> source, AiVideoResultDTO item, int resultIndex) {
        boolean watermarkSubmissionUnknown = WATERMARK_SUBMITTING.equals(item.getWatermarkPersistentId());
        AiVideoWatermarkProgressDTO watermark = storageApi.pollWatermark(
                task.getTaskNo(), resultIndex,
                watermarkSubmissionUnknown ? null : item.getWatermarkPersistentId());
        if (watermark.isComplete()) {
            item.setWatermarkedVideoKey(watermark.getFile().getKey());
            item.setWatermarkedVideoUrl(watermark.getFile().getUrl());
            task.setResultDetail(JSONUtil.toJsonStr(source));
            return settlement.update(task, expected);
        }
        if (watermark.isFailed()) {
            if (expired(task) || watermarkAttemptsExhausted(item)) {
                reviewWatermark(task, expected, source, resultIndex);
                return false;
            }
            // 失败后先退避再重提, 避免确定性失败在轮询周期内反复转码
            item.setWatermarkPersistentId(null);
            task.setResultDetail(JSONUtil.toJsonStr(source));
            task.setNextActionAt(LocalDateTime.now().plusMinutes(WATERMARK_RETRY_MINUTES));
            settlement.update(task, expected);
            return false;
        }
        if (watermarkSubmissionUnknown && watermarkSubmissionTimedOut(item)) {
            // 哨兵超时且产物仍未出现: 上次提交实际未发出, 回收后重新提交
            item.setWatermarkPersistentId(null);
        }
        if (item.getWatermarkPersistentId() == null) {
            if (expired(task) || watermarkAttemptsExhausted(item)) {
                reviewWatermark(task, expected, source, resultIndex);
                return false;
            }
            item.setWatermarkAttempts(item.getWatermarkAttempts() == null ? 1 : item.getWatermarkAttempts() + 1);
            item.setWatermarkPersistentId(WATERMARK_SUBMITTING);
            item.setWatermarkSubmittedAt(System.currentTimeMillis());
            task.setResultDetail(JSONUtil.toJsonStr(source));
            if (!settlement.update(task, expected)) {
                return false;
            }
            item.setWatermarkPersistentId(storageApi.submitWatermark(task.getTaskNo(), resultIndex));
            task.setResultDetail(JSONUtil.toJsonStr(source));
            task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getPollSeconds()));
            settlement.update(task, expected);
            return false;
        }
        task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getPollSeconds()));
        if (expired(task)) {
            reviewWatermark(task, expected, source, resultIndex);
            return false;
        }
        task.setResultDetail(JSONUtil.toJsonStr(source));
        settlement.update(task, expected);
        return false;
    }

    private AiVideoGenerateRes result(AiTaskDTO task, String message) {
        AiVideoGenerateRes result = new AiVideoGenerateRes();
        result.setTaskNo(task.getTaskNo());
        result.setStatus(task.getStatus());
        result.setCost(task.getCost());
        result.setMessage(message);
        return result;
    }

    /**
     * 扫描并推进视频任务
     * @param config 运行参数
     * @return 进入终态或转存阶段的数量
     */
    public int advance(AiVideoRuntimeConfigDTO config) {
        submitQueued(config);
        int count = advanceBatch(config, List.of(AiEnum.TaskStatus.GENERATING, AiEnum.TaskStatus.SUBMITTING));
        return count + advanceBatch(config, List.of(AiEnum.TaskStatus.STORING, AiEnum.TaskStatus.DELIVERY_REVIEW));
    }

    /**
     * 提交到期的排队任务
     *
     * <p>命中供应商队列满即停止本轮后续提交, 生成中任务仍由 {@link #advanceBatch} 继续推进</p>
     *
     * @param config 运行参数
     */
    private void submitQueued(AiVideoRuntimeConfigDTO config) {
        AiVideoTaskScanQuery query = new AiVideoTaskScanQuery();
        query.setStatuses(List.of(AiEnum.TaskStatus.PENDING));
        query.setDueTime(LocalDateTime.now());
        query.setLimit(config.getBatchSize());
        for (AiTaskDTO task : taskRepository.scanVideo(query)) {
            try {
                AiVideoSubmitCommand command = JSONUtil.toBean(task.getVideoSubmitParams(), AiVideoSubmitCommand.class);
                if (submit(task, command, config).queueFull()) {
                    // 队列满时后续排队任务提交也只会被拒, 本轮停止; 生成中任务照常推进
                    break;
                }
            } catch (RuntimeException exception) {
                log.error("视频排队任务提交异常 taskNo={} status={}", task.getTaskNo(), task.getStatus(), exception);
            }
        }
    }

    private int advanceBatch(AiVideoRuntimeConfigDTO config, List<AiEnum.TaskStatus> statuses) {
        AiVideoTaskScanQuery query = new AiVideoTaskScanQuery();
        query.setStatuses(statuses);
        query.setDueTime(LocalDateTime.now());
        query.setLimit(config.getBatchSize());
        List<AiTaskDTO> list = taskRepository.scanVideo(query);
        int count = 0;
        for (AiTaskDTO task : list) {
            AiEnum.TaskStatus original = task.getStatus();
            try {
                if (task.getStatus() == AiEnum.TaskStatus.SUBMITTING) {
                    task.setStatus(AiEnum.TaskStatus.ACCEPTANCE_UNKNOWN);
                    task.setErrorMsg("SUBMIT_ACCEPTANCE_UNKNOWN");
                    settlement.update(task, AiEnum.TaskStatus.SUBMITTING);
                    recordAttempt(taskContext(task, "SUBMIT_ACCEPTANCE_UNKNOWN"), attemptOf(task),
                            elapsedMs(task.getProviderSubmittedAt()), MESSAGE_UNKNOWN);
                } else if (advanceTask(task, config)) {
                    count++;
                }
            } catch (RuntimeException exception) {
                log.error("视频任务推进异常 taskNo={} status={}", task.getTaskNo(), task.getStatus(), exception);
                if (original == AiEnum.TaskStatus.GENERATING || original == AiEnum.TaskStatus.STORING) {
                    task.setStatus(original);
                    task.setNextActionAt(LocalDateTime.now().plusSeconds(RETRY_BACKOFF_SECONDS));
                    try {
                        settlement.update(task, original);
                    } catch (RuntimeException persistenceFailure) {
                        log.error("视频任务退避保存失败 taskNo={}", task.getTaskNo());
                    }
                }
            }
        }
        return count;
    }

    private void requireSameRequest(AiTaskDTO task, AiVideoGenerateReq req) {
        ThrowsException.isTrue(task.getRequestParams() == null || !JSONUtil.toJsonStr(req).equals(
                JSONUtil.toJsonStr(JSONUtil.toBean(task.getRequestParams(), AiVideoGenerateReq.class))), BaseErrorCode.PARAM.getCode(), "同一幂等键不能提交不同参数");
    }

    private void markExpiredMissingResult(AiTaskDTO task) {
        if (task.getHardDeadline() != null && !task.getHardDeadline().isAfter(LocalDateTime.now())) {
            task.setStatus(AiEnum.TaskStatus.DELIVERY_REVIEW);
            task.setNextActionAt(LocalDateTime.now().plusMinutes(REVIEW_DELAY_MINUTES));
            task.setErrorMsg("供应商成功结果缺失，需要人工核对，不自动退款");
            log.error("视频产物缺失需要人工核对 taskNo={}", task.getTaskNo());
        }
    }

    private boolean expired(AiTaskDTO task) {
        return task.getHardDeadline() != null && !task.getHardDeadline().isAfter(LocalDateTime.now());
    }

    /**
     * 水印无法自动完成时转人工核对
     *
     * @param task 任务
     * @param expected 更新前的任务状态
     * @param source 产物快照
     * @param index 产物序号
     * @return 恒为 false
     */
    private boolean reviewWatermark(AiTaskDTO task, AiEnum.TaskStatus expected,
                                    List<AiVideoResultDTO> source, int index) {
        task.setStatus(AiEnum.TaskStatus.DELIVERY_REVIEW);
        task.setErrorMsg(expired(task) ? "视频水印处理超期，请人工核对，不自动退款"
                : "视频水印多次处理失败，请人工核对，不自动退款");
        task.setNextActionAt(LocalDateTime.now().plusMinutes(REVIEW_DELAY_MINUTES));
        task.setResultDetail(JSONUtil.toJsonStr(source));
        settlement.update(task, expected);
        log.error("视频水印处理未完成转人工核对 taskNo={} index={}", task.getTaskNo(), index);
        return false;
    }

    /**
     * 水印自动重试次数是否已用尽
     *
     * @param item 产物进度
     * @return 是否已用尽
     */
    private static boolean watermarkAttemptsExhausted(AiVideoResultDTO item) {
        return item.getWatermarkAttempts() != null && item.getWatermarkAttempts() >= WATERMARK_MAX_ATTEMPTS;
    }

    /**
     * 水印提交哨兵是否已超时
     *
     * @param item 产物进度
     * @return 是否超时, 无提交时间视为超时
     */
    private static boolean watermarkSubmissionTimedOut(AiVideoResultDTO item) {
        return item.getWatermarkSubmittedAt() == null
                || System.currentTimeMillis() - item.getWatermarkSubmittedAt() >= WATERMARK_SUBMIT_TIMEOUT_MILLIS;
    }

    /**
     * 落一条发起前被拦截的调用日志
     *
     * @param accountId 账号 ID
     * @param req       生成参数
     * @param errorCode 错误码
     * @param errorMsg  拦截原因
     */
    private void recordCreateRejected(Long accountId, AiVideoGenerateReq req, String errorCode, String errorMsg) {
        try {
            callLogDomain.recordRejected(new AiTaskCallLogContext(AiEnum.TaskBizType.VIDEO, accountId, null,
                    null, null, modelName(req.getModelId()), 0L, 0L, null, null,
                    reqSummary(req), errorCode), errorMsg);
        } catch (Exception e) {
            log.warn("视频拦截日志落库失败 accountId={}, {}", accountId, e.getMessage());
        }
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
            log.warn("视频调用日志落库失败 taskNo={}, {}", context.getTaskNo(), e.getMessage());
        }
    }

    /**
     * 补一条终态调用日志(成功/失败)
     *
     * @param task     任务(含定价快照)
     * @param status   日志状态
     * @param errorMsg 失败原因
     */
    private void recordFinal(AiTaskDTO task, AiEnum.TaskCallLogStatus status, String errorMsg) {
        try {
            callLogDomain.recordFinal(taskContext(task, null), status, attemptOf(task),
                    elapsedMs(task.getProviderSubmittedAt()), errorMsg);
        } catch (Exception e) {
            log.warn("视频终态日志落库失败 taskNo={}, {}", task.getTaskNo(), e.getMessage());
        }
    }

    /**
     * 任务侧日志上下文(成本与营收取任务上已冻结的快照)
     *
     * @param task      任务
     * @param errorCode 错误码
     * @return 日志上下文
     */
    private AiTaskCallLogContext taskContext(AiTaskDTO task, String errorCode) {
        return new AiTaskCallLogContext(AiEnum.TaskBizType.VIDEO, task.getAccountId(), task.getTaskNo(),
                task.getScene(), sceneValue(task.getScene()), modelName(task.getModelId()),
                task.getModelCost(), task.getCost(), task.getQuantity(),
                task.getProviderTaskId(), task.getRequestParams(), errorCode);
    }

    /**
     * 拦截场景的输入摘要(场景展示名 + 提示词截断)
     *
     * @param req 生成参数
     * @return 摘要文本
     */
    private static String reqSummary(AiVideoGenerateReq req) {
        return StrUtil.format("{}|{}", AiEnum.ModelSceneCode.VIDEO_GENERATE.getValue(),
                StrUtil.maxLength(req.getPrompt(), SUMMARY_MAX_LENGTH));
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
     * 距供应商提交时间的耗时
     *
     * @param start 提交时间
     * @return 毫秒数, 为空返回 0
     */
    private static long elapsedMs(LocalDateTime start) {
        return start == null ? 0L : Duration.between(start, LocalDateTime.now()).toMillis();
    }

    /**
     * 场景代码 → 场景展示名(写日志快照用)
     *
     * @param sceneCode 场景代码
     * @return 展示名, 非视频场景码返回原代码
     */
    private static String sceneValue(String sceneCode) {
        if (sceneCode == null) {
            return null;
        }
        for (AiEnum.ModelSceneCode it : AiEnum.ModelSceneCode.values()) {
            if (it.name().equals(sceneCode)) {
                return it.getValue();
            }
        }
        return sceneCode;
    }

    /**
     * 通过校验的创建参数与定价快照
     *
     * @param scene      场景配置
     * @param ratio      视频比例
     * @param resolution 视频分辨率
     * @param cost       售卖价
     * @param modelCost  模型成本
     */
    private record PreparedVideoCreate(AiModelSceneDTO scene, String ratio, String resolution,
                                       Long cost, Long modelCost) {
    }
}
