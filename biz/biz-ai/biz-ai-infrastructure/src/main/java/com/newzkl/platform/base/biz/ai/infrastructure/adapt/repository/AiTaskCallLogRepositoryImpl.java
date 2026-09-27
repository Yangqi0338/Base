package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskCallLogRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiTaskCallLogDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiTaskCallLogDO;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogDTO;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogQuery;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogStatus;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskBizType;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * AI 调用日志仓储实现
 */
@Repository
@RequiredArgsConstructor
public class AiTaskCallLogRepositoryImpl implements AiTaskCallLogRepository {

    private final AiTaskCallLogDAO dao;

    @Override
    public Long save(AiTaskCallLogDTO log) {
        AiTaskCallLogDO entity = toDO(log);
        dao.insert(entity);
        return entity.getId();
    }

    @Override
    public Page<AiTaskCallLogDTO> page(AiTaskCallLogQuery query) {
        Page<AiTaskCallLogDO> doPage = dao.selectPage(RepositorySupport.page(query),
                new BaseLambdaQueryWrapper<AiTaskCallLogDO>()
                        // Base 扩展方法必须写在继承方法之前: 链式经过 eq 后会退化为 LambdaQueryWrapper, 再调 notEmptyEq 会编译不过
                        .notEmptyEq(AiTaskCallLogDO::getModel, query.getModel())
                        .notEmptyEq(AiTaskCallLogDO::getScene, query.getScene())
                        .eq(query.getBizType() != null, AiTaskCallLogDO::getBizType,
                                query.getBizType() != null ? query.getBizType().name() : null)
                        .eq(query.getAccountId() != null, AiTaskCallLogDO::getAccountId, query.getAccountId())
                        .eq(query.getStatus() != null, AiTaskCallLogDO::getStatus,
                                query.getStatus() != null ? query.getStatus().getCode() : null)
                        .ge(query.getBeginTime() != null, AiTaskCallLogDO::getCreateTime, query.getBeginTime())
                        .le(query.getEndTime() != null, AiTaskCallLogDO::getCreateTime, query.getEndTime())
                        .orderByDesc(AiTaskCallLogDO::getId));
        Page<AiTaskCallLogDTO> dtoPage = new Page<>(doPage.getCurrent(), doPage.getSize(), doPage.getTotal());
        dtoPage.setRecords(doPage.getRecords().stream().map(AiTaskCallLogRepositoryImpl::toDTO).toList());
        return dtoPage;
    }

    /**
     * 日志 → 持久化数据
     *
     * @param log 调用日志
     * @return 持久化数据
     */
    private static AiTaskCallLogDO toDO(AiTaskCallLogDTO log) {
        AiTaskCallLogDO entity = new AiTaskCallLogDO();
        entity.setCallNo(log.getCallNo());
        entity.setTaskNo(log.getTaskNo());
        entity.setBizType(log.getBizType() != null ? log.getBizType().name() : null);
        entity.setAccountId(log.getAccountId());
        entity.setScene(log.getScene());
        entity.setSceneName(log.getSceneName());
        entity.setModel(log.getModel());
        entity.setStatus(log.getStatus() != null ? log.getStatus().getCode() : null);
        entity.setRetried(log.getRetried());
        entity.setAttempt(log.getAttempt());
        entity.setDurationMs(log.getDurationMs());
        entity.setModelCost(log.getModelCost());
        entity.setRevenue(log.getRevenue());
        entity.setQuantity(log.getQuantity());
        entity.setProviderTaskId(log.getProviderTaskId());
        entity.setErrorCode(log.getErrorCode());
        entity.setErrorMsg(log.getErrorMsg());
        entity.setTraceId(log.getTraceId());
        entity.setRequestSummary(log.getRequestSummary());
        return entity;
    }

    /**
     * 持久化数据 → 日志
     *
     * @param entity 持久化数据
     * @return 调用日志, 入参为空返回 null
     */
    private static AiTaskCallLogDTO toDTO(AiTaskCallLogDO entity) {
        if (entity == null) {
            return null;
        }
        AiTaskCallLogDTO log = new AiTaskCallLogDTO();
        log.setId(entity.getId());
        log.setCallNo(entity.getCallNo());
        log.setTaskNo(entity.getTaskNo());
        log.setBizType(StrUtil.isBlank(entity.getBizType()) ? null : AiTaskBizType.valueOf(entity.getBizType()));
        log.setAccountId(entity.getAccountId());
        log.setScene(entity.getScene());
        log.setSceneName(entity.getSceneName());
        log.setModel(entity.getModel());
        log.setStatus(AiTaskCallLogStatus.getByCode(entity.getStatus()));
        log.setRetried(entity.getRetried());
        log.setAttempt(entity.getAttempt());
        log.setDurationMs(entity.getDurationMs());
        log.setModelCost(entity.getModelCost());
        log.setRevenue(entity.getRevenue());
        log.setQuantity(entity.getQuantity());
        log.setProviderTaskId(entity.getProviderTaskId());
        log.setErrorCode(entity.getErrorCode());
        log.setErrorMsg(entity.getErrorMsg());
        log.setTraceId(entity.getTraceId());
        log.setRequestSummary(entity.getRequestSummary());
        log.setCreateTime(entity.getCreateTime());
        return log;
    }
}
