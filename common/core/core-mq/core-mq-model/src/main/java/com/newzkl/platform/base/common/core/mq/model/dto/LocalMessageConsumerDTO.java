package com.newzkl.platform.base.common.core.mq.model.dto;

import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 本地消息消费组处理记录
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class LocalMessageConsumerDTO extends BaseDTO {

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
     * 最近消费时间
     */
    private LocalDateTime consumeTime;

    /**
     * 最近消费错误
     */
    private String consumeErrorMsg;

    /**
     * 消费错误次数
     */
    private Integer consumeErrorCount;
}
