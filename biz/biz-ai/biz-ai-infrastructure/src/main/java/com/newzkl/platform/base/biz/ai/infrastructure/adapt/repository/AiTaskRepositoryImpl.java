package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiTaskDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiTaskDO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * AI 生成任务仓储实现（生图/生视频共用）
 */
@Repository
@RequiredArgsConstructor
public class AiTaskRepositoryImpl implements AiTaskRepository {

    private final AiTaskDAO dao;

    @Override
    public int updateVideo(com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskUpdateCommand command) {
        AiTaskDTO task = command.getTask();
        return dao.update(null, Wrappers.<AiTaskDO>lambdaUpdate()
                .eq(AiTaskDO::getTaskNo, task.getTaskNo())
                .eq(AiTaskDO::getBizType, AiEnum.TaskBizType.VIDEO.name())
                .eq(AiTaskDO::getStatus, command.getExpectedStatus().getCode())
                .eq(AiTaskDO::getVideoVersion, command.getExpectedVersion())
                .set(AiTaskDO::getVideoVersion, command.getExpectedVersion() + 1)
                .set(AiTaskDO::getStatus, task.getStatus().getCode())
                .set(AiTaskDO::getAttemptCount, task.getAttemptCount())
                .set(AiTaskDO::getProviderTaskId, task.getProviderTaskId())
                .set(AiTaskDO::getProviderStatus, task.getProviderStatus())
                .set(AiTaskDO::getProviderTraceId, task.getProviderTraceId())
                .set(AiTaskDO::getProviderSubmittedAt, task.getProviderSubmittedAt())
                .set(AiTaskDO::getHardDeadline, task.getHardDeadline())
                .set(AiTaskDO::getNextActionAt, task.getNextActionAt())
                .set(AiTaskDO::getProviderUrls, task.getProviderUrls() == null ? null : JSONUtil.toJsonStr(task.getProviderUrls()))
                .set(AiTaskDO::getOssUrls, task.getOssUrls() == null ? null : JSONUtil.toJsonStr(task.getOssUrls()))
                .set(AiTaskDO::getResultDetail, task.getResultDetail())
                .set(AiTaskDO::getErrorMsg, task.getErrorMsg())
                .set(AiTaskDO::getFinishTime, task.getFinishTime()));
    }

    @Override
    public List<AiTaskDTO> scanVideo(com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskScanQuery query) {
        return dao.selectPage(new Page<AiTaskDO>(1, query.getLimit(), false),
                new BaseLambdaQueryWrapper<AiTaskDO>()
                        .eq(AiTaskDO::getBizType, AiEnum.TaskBizType.VIDEO.name())
                        .in(AiTaskDO::getStatus, query.getStatuses().stream().map(AiEnum.TaskStatus::getCode).toList())
                        .and(condition -> condition.isNull(AiTaskDO::getNextActionAt)
                                .or().le(AiTaskDO::getNextActionAt, query.getDueTime()))
                        .orderByAsc(AiTaskDO::getNextActionAt))
                .getRecords().stream().map(AiTaskRepositoryImpl::toDTO).toList();
    }

    @Override
    public Long save(AiTaskDTO task) {
        AiTaskDO entity = toDO(task);
        try {
            dao.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new PlatformException(BaseErrorCode.REPEAT.getCode(), "请勿重复提交");
        }
        return entity.getId();
    }

    @Override
    public AiTaskDTO getByTaskNo(Long accountId, String taskNo) {
        return toDTO(dao.selectOne(new BaseLambdaQueryWrapper<AiTaskDO>()
                .eq(AiTaskDO::getAccountId, accountId)
                .eq(AiTaskDO::getTaskNo, taskNo)));
    }

    @Override
    public AiTaskDTO getByIdempotentKey(AiEnum.TaskBizType bizType, Long accountId, String idempotentKey) {
        return toDTO(dao.selectOne(new BaseLambdaQueryWrapper<AiTaskDO>()
                .eq(AiTaskDO::getAccountId, accountId)
                .eq(bizType != null, AiTaskDO::getBizType, bizType != null ? bizType.name() : null)
                .eq(AiTaskDO::getIdempotentKey, idempotentKey)));
    }

    @Override
    public int updateProviderSubmitted(String taskNo, Long providerTaskId, String providerTraceId,
                                       Integer attemptCount) {
        return dao.update(null, Wrappers.<AiTaskDO>lambdaUpdate()
                .set(AiTaskDO::getProviderTaskId, providerTaskId)
                .set(AiTaskDO::getProviderTraceId, providerTraceId)
                .set(AiTaskDO::getAttemptCount, attemptCount)
                .set(AiTaskDO::getStatus, AiEnum.TaskStatus.GENERATING.getCode())
                .eq(AiTaskDO::getTaskNo, taskNo)
                .eq(AiTaskDO::getStatus, AiEnum.TaskStatus.PENDING.getCode()));
    }

    @Override
    public int updateGenerated(String taskNo, List<String> providerUrls, String detailJson) {
        return dao.update(null, Wrappers.<AiTaskDO>lambdaUpdate()
                .set(AiTaskDO::getProviderUrls, providerUrls == null ? null : JSONUtil.toJsonStr(providerUrls))
                .set(AiTaskDO::getResultDetail, detailJson)
                .set(AiTaskDO::getStatus, AiEnum.TaskStatus.STORING.getCode())
                .eq(AiTaskDO::getTaskNo, taskNo)
                .in(AiTaskDO::getStatus,
                        List.of(AiEnum.TaskStatus.PENDING.getCode(), AiEnum.TaskStatus.GENERATING.getCode())));
    }

    @Override
    public int updateStored(String taskNo, List<String> ossUrls) {
        return dao.update(null, Wrappers.<AiTaskDO>lambdaUpdate()
                .set(AiTaskDO::getOssUrls, ossUrls == null ? null : JSONUtil.toJsonStr(ossUrls))
                .set(AiTaskDO::getStatus, AiEnum.TaskStatus.SUCCESS.getCode())
                .set(AiTaskDO::getFinishTime, LocalDateTime.now())
                .eq(AiTaskDO::getTaskNo, taskNo)
                .eq(AiTaskDO::getStatus, AiEnum.TaskStatus.STORING.getCode()));
    }

    @Override
    public int updateFailed(String taskNo, String detailJson, String errorMsg) {
        return dao.update(null, Wrappers.<AiTaskDO>lambdaUpdate()
                .set(AiTaskDO::getResultDetail, detailJson)
                .set(AiTaskDO::getErrorMsg, errorMsg)
                .set(AiTaskDO::getStatus, AiEnum.TaskStatus.FAILED.getCode())
                .set(AiTaskDO::getFinishTime, LocalDateTime.now())
                .eq(AiTaskDO::getTaskNo, taskNo)
                .in(AiTaskDO::getStatus,
                        List.of(AiEnum.TaskStatus.PENDING.getCode(), AiEnum.TaskStatus.GENERATING.getCode(),
                                AiEnum.TaskStatus.STORING.getCode())));
    }

    @Override
    public List<AiTaskDTO> listUnfinished(AiEnum.TaskBizType bizType, Collection<AiEnum.TaskStatus> statuses, int limit) {
        // searchCount=false: 轮询只取数据不要总数, 避免多一次 count
        Page<AiTaskDO> doPage = dao.selectPage(new Page<>(1, limit, false),
                new BaseLambdaQueryWrapper<AiTaskDO>()
                        .eq(bizType != null, AiTaskDO::getBizType, bizType != null ? bizType.name() : null)
                        .in(AiTaskDO::getStatus, statuses.stream().map(AiEnum.TaskStatus::getCode).toList())
                        .orderByAsc(AiTaskDO::getId));
        return doPage.getRecords().stream().map(AiTaskRepositoryImpl::toDTO).toList();
    }

    @Override
    public Page<AiTaskDTO> page(AiEnum.TaskBizType bizType, Long accountId, AiTaskQuery query) {
        Page<AiTaskDO> doPage = dao.selectPage(RepositorySupport.page(query),
                new BaseLambdaQueryWrapper<AiTaskDO>()
                        // Base 扩展方法必须写在继承方法之前: 链式经过 eq/in 后会退化为 LambdaQueryWrapper, 再调 notEmptyEq 会编译不过
                        .notEmptyEq(AiTaskDO::getScene, query.getScene())
                        .eq(AiTaskDO::getAccountId, accountId)
                        .eq(bizType != null, AiTaskDO::getBizType, bizType != null ? bizType.name() : null)
                        .eq(query.getStatus() != null, AiTaskDO::getStatus,
                                query.getStatus() != null ? query.getStatus().getCode() : null)
                        .orderByDesc(AiTaskDO::getId));
        Page<AiTaskDTO> dtoPage = new Page<>(doPage.getCurrent(), doPage.getSize(), doPage.getTotal());
        dtoPage.setRecords(doPage.getRecords().stream().map(AiTaskRepositoryImpl::toDTO).toList());
        return dtoPage;
    }

    /**
     * 任务 → 持久化数据
     *
     * @param dto 任务
     * @return 持久化数据
     */
    private static AiTaskDO toDO(AiTaskDTO dto) {
        AiTaskDO entity = new AiTaskDO();
        entity.setTaskNo(dto.getTaskNo());
        entity.setBizType(dto.getBizType() != null ? dto.getBizType().name() : null);
        entity.setAccountId(dto.getAccountId());
        entity.setModelId(dto.getModelId());
        entity.setScene(dto.getScene());
        entity.setStatus(dto.getStatus() != null ? dto.getStatus().getCode() : null);
        entity.setProviderTaskId(dto.getProviderTaskId());
        entity.setProviderStatus(dto.getProviderStatus());
        entity.setCost(dto.getCost());
        entity.setModelCost(dto.getModelCost());
        entity.setQuantity(dto.getQuantity());
        entity.setAttemptCount(dto.getAttemptCount());
        entity.setRequestParams(dto.getRequestParams());
        entity.setProviderUrls(dto.getProviderUrls() == null ? null : JSONUtil.toJsonStr(dto.getProviderUrls()));
        entity.setOssUrls(dto.getOssUrls() == null ? null : JSONUtil.toJsonStr(dto.getOssUrls()));
        entity.setResultDetail(dto.getResultDetail());
        entity.setErrorMsg(dto.getErrorMsg());
        entity.setIdempotentKey(dto.getIdempotentKey());
        entity.setFinishTime(dto.getFinishTime());
        entity.setVideoVersion(dto.getVideoVersion());
        entity.setVideoSubmitParams(dto.getVideoSubmitParams());
        entity.setNextActionAt(dto.getNextActionAt());
        entity.setProviderSubmittedAt(dto.getProviderSubmittedAt());
        entity.setHardDeadline(dto.getHardDeadline());
        entity.setProviderTraceId(dto.getProviderTraceId());
        return entity;
    }

    /**
     * 持久化数据 → 任务
     *
     * @param entity 持久化数据
     * @return 任务, 入参为空返回 null
     */
    private static AiTaskDTO toDTO(AiTaskDO entity) {
        if (entity == null) {
            return null;
        }
        AiTaskDTO dto = new AiTaskDTO();
        dto.setId(entity.getId());
        dto.setTaskNo(entity.getTaskNo());
        dto.setBizType(StrUtil.isBlank(entity.getBizType()) ? null : AiEnum.TaskBizType.valueOf(entity.getBizType()));
        dto.setAccountId(entity.getAccountId());
        dto.setModelId(entity.getModelId());
        dto.setScene(entity.getScene());
        dto.setStatus(AiEnum.TaskStatus.getByCode(entity.getStatus()));
        dto.setProviderTaskId(entity.getProviderTaskId());
        dto.setProviderStatus(entity.getProviderStatus());
        dto.setCost(entity.getCost());
        dto.setModelCost(entity.getModelCost());
        dto.setQuantity(entity.getQuantity());
        dto.setAttemptCount(entity.getAttemptCount());
        dto.setRequestParams(entity.getRequestParams());
        dto.setProviderUrls(StrUtil.isBlank(entity.getProviderUrls())
                ? null : JSONUtil.toList(entity.getProviderUrls(), String.class));
        dto.setOssUrls(StrUtil.isBlank(entity.getOssUrls())
                ? null : JSONUtil.toList(entity.getOssUrls(), String.class));
        dto.setResultDetail(entity.getResultDetail());
        dto.setErrorMsg(entity.getErrorMsg());
        dto.setIdempotentKey(entity.getIdempotentKey());
        dto.setFinishTime(entity.getFinishTime());
        dto.setVideoVersion(entity.getVideoVersion());
        dto.setVideoSubmitParams(entity.getVideoSubmitParams());
        dto.setNextActionAt(entity.getNextActionAt());
        dto.setProviderSubmittedAt(entity.getProviderSubmittedAt());
        dto.setHardDeadline(entity.getHardDeadline());
        dto.setProviderTraceId(entity.getProviderTraceId());
        dto.setCreateTime(entity.getCreateTime());
        dto.setUpdateTime(entity.getUpdateTime());
        return dto;
    }
}
