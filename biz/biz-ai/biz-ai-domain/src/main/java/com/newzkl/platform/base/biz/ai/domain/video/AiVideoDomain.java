package com.newzkl.platform.base.biz.ai.domain.video;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoStorageApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.PlatformFileApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.task.*;
import com.newzkl.platform.base.biz.ai.model.video.*;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 视频生成任务领域服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AiVideoDomain {
    private static final String MESSAGE_QUOTA_FULL = "当前视频生成任务已满，请稍后再试，本次未扣费";
    private static final String MESSAGE_UNKNOWN = "供应商受理状态暂无法确认，请联系客服核对，平台不会重复提交";
    private static final String MESSAGE_SUBMIT_FAILED = "视频生成提交失败，营销金已退回";
    private final AiTaskRepository tasks;
    private final AiVideoSettlementDomain settlement;
    private final AiVideoProviderApi provider;
    private final AiVideoStorageApi storage;
    private final AiModelConfigApi modelConfig;
    private final AiMediaPriceDomain prices;
    private final PlatformFileApi files;

    /**
     * 创建视频任务
     *
     * @param accountId 当前账号
     * @param req 生成参数
     * @param config 运行参数
     * @return 创建结果或满额提示
     */
    public AiVideoGenerateRes create(Long accountId, AiVideoGenerateReq req, AiVideoRuntimeConfigDTO config) {
        AiTaskDTO existing = tasks.getByIdempotentKey(AiEnum.TaskBizType.VIDEO, accountId, req.getIdempotentKey());
        if (existing != null) {
            requireSameRequest(existing, req);
            return result(existing, "请勿重复提交");
        }
        AiModelSceneDTO scene = modelConfig.requireVideoScene(req.getModelId());
        String ratio = req.getRatio();
        if (ratio == null && scene.getRatios() != null && !scene.getRatios().isEmpty()) {
            ratio = scene.getRatios().get(0);
        }
        String resolution = req.getResolution();
        if (resolution == null && scene.getResolutions() != null && !scene.getResolutions().isEmpty()) {
            resolution = scene.getResolutions().get(0);
        }
        if (scene.getRatios() != null && !scene.getRatios().isEmpty()
                && !scene.getRatios().contains(ratio)) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "视频比例不在模型场景支持范围");
        }
        if (scene.getResolutions() != null && !scene.getResolutions().isEmpty()
                && !scene.getResolutions().contains(resolution)) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "视频分辨率不在模型场景支持范围");
        }
        int duration = req.getDuration() == null ? 10 : req.getDuration();
        if ((scene.getMinDuration() != null && duration < scene.getMinDuration())
                || (scene.getMaxDuration() != null && duration > scene.getMaxDuration())) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "视频时长不在模型场景支持范围");
        }
        if (req.getImageUrls() == null || req.getImageUrls().isEmpty()
                || req.getImageUrls().size() > Math.min(4, scene.getInputImageCount() == null ? 4 : scene.getInputImageCount())
                || req.getItemDescription() == null || req.getItemDescription().isBlank()
                || req.getItemDescription().length() > Math.min(3000, scene.getDescriptionLimit() == null ? 3000 : scene.getDescriptionLimit())) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品图片或描述不符合视频生成要求");
        }
        for (String url : req.getImageUrls()) {
            if (url == null || !url.startsWith("https://")) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品图片必须使用平台 HTTPS 地址");
            }
            com.newzkl.platform.base.biz.ai.model.storage.PlatformFileMeta meta = files.verify(url);
            long maximum = (scene.getInputImageSizeMaxKb() == null ? 10 * 1024 : scene.getInputImageSizeMaxKb()) * 1024L;
            if (meta == null || meta.getSizeBytes() == null || meta.getSizeBytes() <= 0 || meta.getSizeBytes() > maximum) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品图片大小不符合要求");
            }
            String format = meta.getFormat() == null ? "" : meta.getFormat().toLowerCase(java.util.Locale.ROOT);
            if (!List.of("image/jpeg", "image/png", "image/webp", "jpg", "jpeg", "png", "webp").contains(format)) {
                throw new PlatformException(BaseErrorCode.PARAM.getCode(), "商品图片格式不符合要求");
            }
        }
        Money price = prices.requireConfigured(AiVideoPricingRule.code(resolution)).getUnitPrice();
        Money cost = AiVideoPricingRule.total(price, duration);
        if (cost == null || cost.smallerThan(Money.of("0.01"))) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "视频价格配置无效");
        }
        AiVideoSubmitCommand command = new AiVideoSubmitCommand();
        command.setModelId(req.getModelId());
        command.setImageUrls(req.getImageUrls());
        command.setItemDescription(req.getItemDescription());
        command.setRatio(ratio);
        command.setResolution(resolution);
        command.setDuration(duration);
        command.setEnableVoiceover(Boolean.TRUE.equals(req.getEnableVoiceover()));
        command.setEnableSubtitle(Boolean.TRUE.equals(req.getEnableSubtitle()));
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        task.setBizType(AiEnum.TaskBizType.VIDEO);
        task.setAccountId(accountId);
        task.setModelId(req.getModelId());
        task.setScene(scene.getSceneCode());
        task.setStatus(AiEnum.TaskStatus.PENDING);
        task.setVideoVersion(0L);
        task.setCost(cost);
        task.setModelCost(AiVideoPricingRule.total(
                prices.requireConfigured(AiVideoPricingRule.code(resolution)).getModelCost(), duration));
        task.setQuantity(1);
        task.setAttemptCount(0);
        task.setIdempotentKey(req.getIdempotentKey());
        task.setRequestParams(JSONUtil.toJsonStr(req));
        task.setVideoSubmitParams(JSONUtil.toJsonStr(command));
        task.setNextActionAt(LocalDateTime.now());
        AiTaskDTO reserved = settlement.reserve(task, config);
        if (reserved == null) {
            AiVideoGenerateRes full = new AiVideoGenerateRes();
            full.setMessage(MESSAGE_QUOTA_FULL);
            return full;
        }
        if (!task.getTaskNo().equals(reserved.getTaskNo())) {
            requireSameRequest(reserved, req);
            return result(reserved, "请勿重复提交");
        }
        return submit(task, command, config);
    }

    private AiVideoGenerateRes submit(AiTaskDTO task, AiVideoSubmitCommand command, AiVideoRuntimeConfigDTO config) {
        if (task.getStatus() != AiEnum.TaskStatus.PENDING || !Integer.valueOf(0).equals(task.getAttemptCount())) {
            return result(task, "任务正在处理中，请勿重复提交");
        }
        task.setStatus(AiEnum.TaskStatus.SUBMITTING);
        task.setAttemptCount(1);
        task.setProviderSubmittedAt(LocalDateTime.now());
        task.setHardDeadline(task.getProviderSubmittedAt().plusHours(48));
        task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getLeaseSeconds()));
        if (!settlement.update(task, AiEnum.TaskStatus.PENDING)) {
            return result(task, "任务正在处理中，请勿重复提交");
        }
        AiVideoProviderResultDTO submitted;
        try {
            submitted = provider.submitOnce(command);
        } catch (RuntimeException exception) {
            submitted = new AiVideoProviderResultDTO();
            submitted.setErrorCode("SUBMIT_ACCEPTANCE_UNKNOWN");
            log.error("视频提交受理待核对 taskNo={}", task.getTaskNo());
        }
        if (submitted.isRejected()) {
            task.setErrorMsg(submitted.getErrorCode());
            settlement.failAndRefund(task);
            return result(task, MESSAGE_SUBMIT_FAILED);
        }
        if (!submitted.isAccepted() || submitted.getProviderTaskId() == null) {
            task.setStatus(AiEnum.TaskStatus.ACCEPTANCE_UNKNOWN);
            task.setErrorMsg(submitted.getErrorCode());
            settlement.update(task, AiEnum.TaskStatus.SUBMITTING);
            return result(task, MESSAGE_UNKNOWN);
        }
        task.setProviderTaskId(submitted.getProviderTaskId());
        task.setProviderTraceId(submitted.getTraceId());
        task.setStatus(AiEnum.TaskStatus.GENERATING);
        task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getPollSeconds()));
        boolean saved = false;
        for (int attempt = 0; attempt < 3 && !saved; attempt++) {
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
        return result(task, null);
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
        if (task.getHardDeadline() != null && task.getHardDeadline().isBefore(LocalDateTime.now().plusHours(2))) {
            log.warn("视频任务进入临期抢救窗口 taskNo={} status={}", task.getTaskNo(), expected);
        }
        task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getLeaseSeconds()));
        if (!settlement.update(task, expected)) {
            return false;
        }
        if (task.getStatus() == AiEnum.TaskStatus.GENERATING) {
            AiVideoProviderResultDTO result = provider.query(task.getProviderTaskId());
            task.setProviderStatus(result.getStatusValue());
            if (Integer.valueOf(4).equals(result.getStatusValue())) {
                task.setProviderUrls(result.getResults() == null ? List.of() : result.getResults().stream()
                        .map(AiVideoResultDTO::getProviderVideoUrl).filter(java.util.Objects::nonNull).toList());
                task.setResultDetail(JSONUtil.toJsonStr(result.getResults()));
                return settlement.recordGenerated(task);
            }
            if (Integer.valueOf(-1).equals(result.getStatusValue()) || Integer.valueOf(-2).equals(result.getStatusValue())) {
                task.setErrorMsg(result.getErrorCode());
                return settlement.failAndRefund(task);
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
                    task.setNextActionAt(LocalDateTime.now().plusMinutes(15));
                    settlement.update(task, expected);
                    log.error("视频交付待核对 taskNo={}", task.getTaskNo());
                } else {
                    task.setNextActionAt(LocalDateTime.now().plusSeconds(Math.max(30, config.getPollSeconds())));
                    settlement.update(task, expected);
                    log.error("视频转存待重试 taskNo={}", task.getTaskNo());
                }
                return false;
            }
        }
        return false;
    }

    private boolean store(AiTaskDTO task, AiVideoRuntimeConfigDTO config, AiEnum.TaskStatus expected) {
        List<AiVideoResultDTO> source = task.getResultDetail() == null ? List.of()
                : JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class);
        if (source.isEmpty()) {
            AiVideoProviderResultDTO refreshed = provider.query(task.getProviderTaskId());
            task.setResultDetail(JSONUtil.toJsonStr(refreshed.getResults()));
            task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getPollSeconds()));
            markExpiredMissingResult(task);
            settlement.update(task, expected);
            return false;
        }
        List<AiVideoResultDTO> stored = new java.util.ArrayList<>();
        for (int resultIndex = 0; resultIndex < source.size(); resultIndex++) {
            AiVideoResultDTO item = source.get(resultIndex);
            if (item.getProviderVideoUrl() == null || item.getProviderCoverUrl() == null) {
                AiVideoProviderResultDTO refreshed = provider.query(task.getProviderTaskId());
                task.setResultDetail(JSONUtil.toJsonStr(refreshed.getResults()));
                task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getPollSeconds()));
                markExpiredMissingResult(task);
                settlement.update(task, expected);
                return false;
            }
            AiVideoTransferCommand command = new AiVideoTransferCommand();
            command.setTaskNo(task.getTaskNo());
            command.setIndex(resultIndex);
            command.setSourceUrl(item.getProviderVideoUrl());
            if (item.getVideoUrl() == null) {
                AiVideoStoredFileDTO video = storage.transfer(command);
                item.setVideoKey(video.getKey());
                item.setVideoUrl(video.getUrl());
                item.setVideoSizeBytes(video.getSizeBytes());
                item.setVideoHash(video.getHash());
                task.setResultDetail(JSONUtil.toJsonStr(source));
                task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getLeaseSeconds()));
                if (!settlement.update(task, expected)) {
                    return false;
                }
            }
            if (item.getCoverUrl() == null && item.getProviderCoverUrl() != null) {
                command.setCover(true);
                command.setSourceUrl(item.getProviderCoverUrl());
                AiVideoStoredFileDTO cover = storage.transfer(command);
                item.setCoverKey(cover.getKey());
                item.setCoverUrl(cover.getUrl());
                item.setCoverSizeBytes(cover.getSizeBytes());
                item.setCoverHash(cover.getHash());
                task.setResultDetail(JSONUtil.toJsonStr(source));
                task.setNextActionAt(LocalDateTime.now().plusSeconds(config.getLeaseSeconds()));
                if (!settlement.update(task, expected)) {
                    return false;
                }
            }
            stored.add(item);
        }
        task.setOssUrls(stored.stream().map(AiVideoResultDTO::getVideoUrl).toList());
        task.setResultDetail(JSONUtil.toJsonStr(stored));
        task.setStatus(AiEnum.TaskStatus.SUCCESS);
        task.setFinishTime(LocalDateTime.now());
        return settlement.update(task, expected);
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
     * 查询视频任务结果
     * @param accountId 登录账号
     * @param taskNo 平台任务号
     * @return 任务结果
     */
    public AiVideoTaskRes queryResult(Long accountId, String taskNo) {
        AiTaskDTO task = tasks.getByTaskNo(accountId, taskNo);
        if (task == null || task.getBizType() != AiEnum.TaskBizType.VIDEO) {
            throw new PlatformException(BaseErrorCode.NODATA.getCode(), "视频任务不存在");
        }
        AiVideoTaskRes result = new AiVideoTaskRes();
        result.setTaskNo(task.getTaskNo());
        result.setStatus(task.getStatus());
        result.setCost(task.getCost());
        result.setMessage(task.getStatus() == AiEnum.TaskStatus.STORING ? "视频转存中" : task.getStatus().getValue());
        result.setCreateTime(task.getCreateTime());
        result.setResults(publicResults(task));
        return result;
    }

    /**
     * 扫描并推进视频任务
     * @param config 运行参数
     * @return 进入终态或转存阶段的数量
     */
    public int advance(AiVideoRuntimeConfigDTO config) {
        int count = advanceBatch(config, List.of(AiEnum.TaskStatus.PENDING, AiEnum.TaskStatus.GENERATING, AiEnum.TaskStatus.SUBMITTING));
        return count + advanceBatch(config, List.of(AiEnum.TaskStatus.STORING, AiEnum.TaskStatus.DELIVERY_REVIEW));
    }

    private int advanceBatch(AiVideoRuntimeConfigDTO config, List<AiEnum.TaskStatus> statuses) {
        AiVideoTaskScanQuery query = new AiVideoTaskScanQuery();
        query.setStatuses(statuses);
        query.setDueTime(LocalDateTime.now());
        query.setLimit(config.getBatchSize());
        List<AiTaskDTO> list = tasks.scanVideo(query);
        int count = 0;
        for (AiTaskDTO task : list) {
            AiEnum.TaskStatus original = task.getStatus();
            try {
                if (task.getStatus() == AiEnum.TaskStatus.PENDING) {
                    AiVideoSubmitCommand command = JSONUtil.toBean(task.getVideoSubmitParams(), AiVideoSubmitCommand.class);
                    submit(task, command, config);
                } else if (task.getStatus() == AiEnum.TaskStatus.SUBMITTING) {
                    task.setStatus(AiEnum.TaskStatus.ACCEPTANCE_UNKNOWN);
                    task.setErrorMsg("SUBMIT_ACCEPTANCE_UNKNOWN");
                    settlement.update(task, AiEnum.TaskStatus.SUBMITTING);
                } else if (advanceTask(task, config)) {
                    count++;
                }
            } catch (RuntimeException exception) {
                log.error("视频任务推进异常 taskNo={} status={}", task.getTaskNo(), task.getStatus());
                if (original == AiEnum.TaskStatus.GENERATING || original == AiEnum.TaskStatus.STORING) {
                    task.setStatus(original);
                    task.setNextActionAt(LocalDateTime.now().plusSeconds(120));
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

    /**
     * 查询视频任务分页
     * @param accountId 登录账号
     * @param query 查询条件
     * @return 分页结果
     */
    public Page<AiVideoTaskRes> page(Long accountId, AiTaskQuery query) {
        Page<AiTaskDTO> source = tasks.page(AiEnum.TaskBizType.VIDEO, accountId, query);
        Page<AiVideoTaskRes> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(source.getRecords().stream().map(this::toResult).toList());
        return result;
    }

    private AiVideoTaskRes toResult(AiTaskDTO task) {
        AiVideoTaskRes result = new AiVideoTaskRes();
        result.setTaskNo(task.getTaskNo());
        result.setStatus(task.getStatus());
        result.setCost(task.getCost());
        result.setCreateTime(task.getCreateTime());
        result.setResults(publicResults(task));
        return result;
    }

    private List<AiVideoResultDTO> publicResults(AiTaskDTO task) {
        if (task.getStatus() != AiEnum.TaskStatus.SUCCESS || task.getResultDetail() == null) {
            return List.of();
        }
        return JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).stream().map(item -> {
            AiVideoResultDTO result = new AiVideoResultDTO();
            result.setVideoUrl(item.getVideoUrl());
            result.setCoverUrl(item.getCoverUrl());
            result.setDuration(item.getDuration());
            return result;
        }).toList();
    }

    private void requireSameRequest(AiTaskDTO task, AiVideoGenerateReq req) {
        if (task.getRequestParams() == null || !JSONUtil.toJsonStr(req).equals(
                JSONUtil.toJsonStr(JSONUtil.toBean(task.getRequestParams(), AiVideoGenerateReq.class)))) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "同一幂等键不能提交不同参数");
        }
    }

    private void markExpiredMissingResult(AiTaskDTO task) {
        if (task.getHardDeadline() != null && !task.getHardDeadline().isAfter(LocalDateTime.now())) {
            task.setStatus(AiEnum.TaskStatus.DELIVERY_REVIEW);
            task.setNextActionAt(LocalDateTime.now().plusMinutes(15));
            task.setErrorMsg("供应商成功结果缺失，需要人工核对，不自动退款");
            log.error("视频产物缺失需要人工核对 taskNo={}", task.getTaskNo());
        }
    }
}
