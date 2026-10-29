package com.newzkl.platform.base.common.core.mq.model.query;

import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import lombok.Data;


import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;


import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 本地消息消费组记录查询条件
 *
 * <p>汇聚 {@code LocalMessageConsumerDAO} 原 {@code getLw(localMessageId, consumerGroup)}、
 * {@code getLwByIdAndConsumeState} 与 {@code getLwToClaim} 三处入参; 字段为空时不追加对应条件,
 * {@code staleBefore} 非空时追加可抢占状态分支。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LocalMessageConsumerQuery extends QuerySupport {

    /**
     * 消费记录主键
     */
    private Long id;

    /**
     * 本地消息标识
     */
    private Long localMessageId;

    /**
     * 消费组标识
     */
    private String consumerGroup;

    /**
     * 消费状态
     */
    private MQEnum.ConsumeState consumeState;

    /**
     * 抢占用超时阈值
     * @ext 非空时追加 WAIT / FAIL / 超时 PROCESSING 的可抢占条件
     */
    private LocalDateTime staleBefore;
}
