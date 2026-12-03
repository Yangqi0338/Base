package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiTaskDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiTaskDO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskScanQuery;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskUpdateCommand;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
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
public class AiTaskRepositoryImpl extends RepositorySupport implements AiTaskRepository {

    private final AiTaskDAO dao;

    @Override
    public int updateVideo(AiVideoTaskUpdateCommand command) {
        AiTaskDTO task = command.getTask();
        AiTaskQuery query = new AiTaskQuery();
        query.setTaskNo(task.getTaskNo());
        query.setBizType(AiEnum.TaskBizType.VIDEO);
        query.setStatus(command.getExpectedStatus());
        query.setVideoVersion(command.getExpectedVersion());
        return dao.update(null, dao.getLw(query)
                .toUpdate()
                .set(AiTaskDO::getVideoVersion, command.getExpectedVersion() + 1)
                .set(AiTaskDO::getStatus, task.getStatus())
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
                .set(AiTaskDO::getFinishTime, task.getFinishTime())
                .set(AiTaskDO::getCategory, task.getCategory())
        );
    }

    @Override
    public List<AiTaskDTO> scanVideo(AiVideoTaskScanQuery query) {
        AiTaskQuery taskQuery = scanQuery(query);
        return dao.selectPage(new Page<AiTaskDO>(1, query.getLimit(), false), dao.getLw(taskQuery))
                .getRecords().stream().map(AiTaskRepositoryImpl::toDTO).toList();
    }

    @Override
    public Long save(AiTaskDTO task) {
        AiTaskDO entity = toDO(task);
        try {
            dao.insert(entity);
        } catch (DuplicateKeyException e) {
            ThrowsException.exception(BaseErrorCode.REPEAT.getCode(), "请勿重复提交");
        }
        return entity.getId();
    }

    @Override
    public AiTaskDTO getByTaskNo(Long accountId, String taskNo) {
        AiTaskQuery query = new AiTaskQuery();
        query.setAccountId(accountId);
        query.setTaskNo(taskNo);
        return toDTO(getOne(dao, dao.getLw(query)));
    }

    @Override
    public List<AiTaskDTO> listByBatchNo(Long accountId, String batchNo, AiEnum.TaskBizType bizType) {
        AiTaskQuery query = new AiTaskQuery();
        query.setAccountId(accountId);
        query.setBatchNo(batchNo);
        query.setBizType(bizType);
        query.addSortField("id");
        return dao.selectList(dao.getLw(query)).stream().map(AiTaskRepositoryImpl::toDTO).toList();
    }

    @Override
    public AiTaskDTO getByIdempotentKey(AiEnum.TaskBizType bizType, Long accountId, String idempotentKey) {
        AiTaskQuery query = new AiTaskQuery();
        query.setBizType(bizType);
        query.setAccountId(accountId);
        query.setIdempotentKey(idempotentKey);
        return toDTO(getOne(dao, dao.getLw(query)));
    }

    @Override
    public int updateProviderSubmitted(String taskNo, Long providerTaskId, String providerTraceId,
                                       Integer attemptCount) {
        AiTaskQuery query = taskNoStatusQuery(taskNo, AiEnum.TaskStatus.PENDING);
        return dao.update(null, dao.getLw(query)
                .toUpdate()
                .set(AiTaskDO::getProviderTaskId, providerTaskId)
                .set(AiTaskDO::getProviderTraceId, providerTraceId)
                .set(AiTaskDO::getAttemptCount, attemptCount)
                .set(AiTaskDO::getStatus, AiEnum.TaskStatus.GENERATING));
    }

    @Override
    public int updateGenerated(String taskNo, List<String> providerUrls, String detailJson) {
        AiTaskQuery query = taskNoStatusesQuery(taskNo,
                List.of(AiEnum.TaskStatus.PENDING, AiEnum.TaskStatus.GENERATING));
        return dao.update(null, dao.getLw(query)
                .toUpdate()
                .set(AiTaskDO::getProviderUrls, providerUrls == null ? null : JSONUtil.toJsonStr(providerUrls))
                .set(AiTaskDO::getResultDetail, detailJson)
                .set(AiTaskDO::getStatus, AiEnum.TaskStatus.STORING));
    }

    @Override
    public int updateStored(String taskNo, List<String> ossUrls) {
        AiTaskQuery query = taskNoStatusQuery(taskNo, AiEnum.TaskStatus.STORING);
        return dao.update(null, dao.getLw(query)
                .toUpdate()
                .set(AiTaskDO::getOssUrls, ossUrls == null ? null : JSONUtil.toJsonStr(ossUrls))
                .set(AiTaskDO::getStatus, AiEnum.TaskStatus.SUCCESS)
                .set(AiTaskDO::getFinishTime, LocalDateTime.now()));
    }

    @Override
    public int updateFailed(String taskNo, String detailJson, String errorMsg) {
        AiTaskQuery query = taskNoStatusesQuery(taskNo,
                List.of(AiEnum.TaskStatus.PENDING, AiEnum.TaskStatus.GENERATING, AiEnum.TaskStatus.STORING));
        return dao.update(null, dao.getLw(query)
                .toUpdate()
                .set(AiTaskDO::getResultDetail, detailJson)
                .set(AiTaskDO::getErrorMsg, errorMsg)
                .set(AiTaskDO::getStatus, AiEnum.TaskStatus.FAILED)
                .set(AiTaskDO::getFinishTime, LocalDateTime.now()));
    }

    @Override
    public List<AiTaskDTO> listUnfinished(AiEnum.TaskBizType bizType, Collection<AiEnum.TaskStatus> statuses, int limit) {
        AiTaskQuery query = new AiTaskQuery();
        query.setBizType(bizType);
        query.setStatuses(List.copyOf(statuses));
        query.addSortField(AiTaskQuery.SortField.DEFAULT);
        // searchCount=false: 轮询只取数据不要总数, 避免多一次 count
        Page<AiTaskDO> doPage = dao.selectPage(new Page<>(1, limit, false), dao.getLw(query));
        return doPage.getRecords().stream().map(AiTaskRepositoryImpl::toDTO).toList();
    }

    @Override
    public Page<AiTaskDTO> page(AiEnum.TaskBizType bizType, Long accountId, AiTaskQuery query) {
        query.setAccountId(accountId);
        query.setBizType(bizType);
        Page<AiTaskDO> doPage = dao.selectPage(RepositorySupport.page(query), dao.getLw(query));
        Page<AiTaskDTO> dtoPage = new Page<>(doPage.getCurrent(), doPage.getSize(), doPage.getTotal());
        dtoPage.setRecords(doPage.getRecords().stream().map(AiTaskRepositoryImpl::toDTO).toList());
        return dtoPage;
    }

    /**
     * 构造任务号 + 单状态查询条件
     *
     * @param taskNo 本平台任务号
     * @param status 任务状态
     * @return 查询条件
     */
    private static AiTaskQuery taskNoStatusQuery(String taskNo, AiEnum.TaskStatus status) {
        AiTaskQuery query = new AiTaskQuery();
        query.setTaskNo(taskNo);
        query.setStatus(status);
        return query;
    }

    /**
     * 构造任务号 + 状态集合查询条件
     *
     * @param taskNo   本平台任务号
     * @param statuses 任务状态集合
     * @return 查询条件
     */
    private static AiTaskQuery taskNoStatusesQuery(String taskNo, List<AiEnum.TaskStatus> statuses) {
        AiTaskQuery query = new AiTaskQuery();
        query.setTaskNo(taskNo);
        query.setStatuses(statuses);
        return query;
    }

    /**
     * 构造视频任务到期扫描条件
     *
     * @param scanQuery 待扫描状态与到期时间
     * @return 查询条件
     */
    private static AiTaskQuery scanQuery(AiVideoTaskScanQuery scanQuery) {
        AiTaskQuery query = new AiTaskQuery();
        query.setBizType(AiEnum.TaskBizType.VIDEO);
        query.setStatuses(List.copyOf(scanQuery.getStatuses()));
        query.setNextActionDueTime(scanQuery.getDueTime());
        query.addSortField(AiTaskQuery.SortField.NEXT_ACTION);
        return query;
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
        entity.setBatchNo(dto.getBatchNo());
        entity.setBizType(dto.getBizType());
        entity.setAccountId(dto.getAccountId());
        entity.setModelId(dto.getModelId());
        entity.setScene(dto.getScene());
        entity.setStatus(dto.getStatus());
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
        entity.setCategory(dto.getCategory());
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
        dto.setBatchNo(entity.getBatchNo());
        dto.setBizType(entity.getBizType());
        dto.setAccountId(entity.getAccountId());
        dto.setModelId(entity.getModelId());
        dto.setScene(entity.getScene());
        dto.setStatus(entity.getStatus());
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
        dto.setCategory(entity.getCategory());
        dto.setCreateTime(entity.getCreateTime());
        dto.setUpdateTime(entity.getUpdateTime());
        return dto;
    }
}
