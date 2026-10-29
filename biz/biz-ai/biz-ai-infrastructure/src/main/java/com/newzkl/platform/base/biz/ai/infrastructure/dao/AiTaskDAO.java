package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiTaskDO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 生成任务数据库访问接口
 */
@Mapper
public interface AiTaskDAO extends BaseMapper<AiTaskDO> {

    /**
     * 构建 AI 生成任务查询条件
     *
     * <p>各查询字段的条件分支:</p>
     * <ul>
     *   <li>场景、账号、业务类型、状态、任务号、幂等键、视频并发版本按非空追加等值条件;</li>
     *   <li>状态集合按非空追加 in 条件;</li>
     *   <li>到期扫描字段非空时追加 {@code next_action_at} 为空或到期的分支;</li>
     *   <li>排序按查询对象的排序标记追加, 无标记时不排序。</li>
     * </ul>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<AiTaskDO> getLw(AiTaskQuery query) {
        BaseLambdaQueryWrapper<AiTaskDO> wrapper = new BaseLambdaQueryWrapper<>(AiTaskDO.class);
        // Base 扩展方法必须写在继承方法之前: 链式经过 eq/in 后会退化为 LambdaQueryWrapper, 再调 notEmptyEq 会编译不过
        wrapper.notEmptyEq(AiTaskDO::getScene, query.getScene());
        wrapper.eq(query.getAccountId() != null, AiTaskDO::getAccountId, query.getAccountId());
        wrapper.eq(query.getBizType() != null, AiTaskDO::getBizType,
                query.getBizType() == null ? null : query.getBizType().name());
        wrapper.eq(query.getStatus() != null, AiTaskDO::getStatus,
                query.getStatus() == null ? null : query.getStatus().getCode());
        wrapper.notEmptyEq(AiTaskDO::getTaskNo, query.getTaskNo());
        wrapper.notEmptyEq(AiTaskDO::getIdempotentKey, query.getIdempotentKey());
        wrapper.eq(query.getVideoVersion() != null, AiTaskDO::getVideoVersion, query.getVideoVersion());
        if (query.getStatuses() != null && !query.getStatuses().isEmpty()) {
            wrapper.in(AiTaskDO::getStatus, query.getStatuses().stream().map(AiEnum.TaskStatus::getCode).toList());
        }
        if (query.getNextActionDueTime() != null) {
            wrapper.and(condition -> condition.isNull(AiTaskDO::getNextActionAt)
                    .or().le(AiTaskDO::getNextActionAt, query.getNextActionDueTime()));
        }
        if (Boolean.TRUE.equals(query.getOrderByNextActionAtAsc())) {
            wrapper.orderByAsc(AiTaskDO::getNextActionAt);
        }
        if (Boolean.TRUE.equals(query.getOrderByIdAsc())) {
            wrapper.orderByAsc(AiTaskDO::getId);
        }
        if (Boolean.TRUE.equals(query.getOrderByIdDesc())) {
            wrapper.orderByDesc(AiTaskDO::getId);
        }
        wrapper.orderBy(query);
        return wrapper;
    }
}
