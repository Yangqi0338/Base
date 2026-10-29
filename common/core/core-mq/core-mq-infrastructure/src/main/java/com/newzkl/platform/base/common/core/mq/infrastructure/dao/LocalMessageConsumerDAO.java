package com.newzkl.platform.base.common.core.mq.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mq.infrastructure.entity.LocalMessageConsumerDO;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.mq.model.query.LocalMessageConsumerQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 本地消息消费组记录 DAO
 *
 * <p>原 {@code getLw(localMessageId, consumerGroup)}、{@code getLwByIdAndConsumeState} 与
 * {@code getLwToClaim} 三个条件方法已收敛为单个 {@link #getLw(LocalMessageConsumerQuery)}:
 * 主键、本地消息、消费组、消费状态由查询对象携带, {@code staleBefore} 非空时追加可抢占状态分支。</p>
 */
@Mapper
public interface LocalMessageConsumerDAO extends BaseMapper<LocalMessageConsumerDO> {

    /**
     * 构建消费组记录查询条件
     *
     * <p>抢占用法: WAIT / FAIL 可直接抢; PROCESSING 仅在消费时间超过 {@code staleBefore} 时可抢占。</p>
     *
     * @param query 查询条件
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<LocalMessageConsumerDO> getLw(LocalMessageConsumerQuery query) {
        BaseLambdaQueryWrapper<LocalMessageConsumerDO> lw = new BaseLambdaQueryWrapper<>(LocalMessageConsumerDO.class);
        lw.notNullEq(LocalMessageConsumerDO::getId, query.getId())
                .notNullEq(LocalMessageConsumerDO::getLocalMessageId, query.getLocalMessageId())
                .notNullEq(LocalMessageConsumerDO::getConsumerGroup, query.getConsumerGroup())
                .notNullEq(LocalMessageConsumerDO::getConsumeState, query.getConsumeState());
        if (query.getStaleBefore() != null) {
            lw.and(condition -> condition
                    .eq(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.WAIT)
                    .or(or -> or.eq(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.FAIL))
                    .or(or -> or.eq(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.PROCESSING)
                            .lt(LocalMessageConsumerDO::getConsumeTime, query.getStaleBefore())));
        }
        lw.orderBy(query);
        return lw;
    }
}
