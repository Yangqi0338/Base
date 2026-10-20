package com.newzkl.platform.base.common.core.mq.model.dto;

import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 本地消息 DTO
 *
 * <p>字段镜像 LocalMessageDO (去基类 id/time)。</p>
 *
 * @author fang
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LocalMessageDTO extends BaseDTO {

    /**
     * 消息主题
     */
    private String topic;

    /**
     * 消息标签
     */
    private String tag;

    /**
     * 外部唯一键
     * @ext 用于延迟消息唤醒
     */
    private String outKey;

    /**
     * 发送状态
     */
    private MQEnum.SendState sendState;

    /**
     * 消息体 JSON
     */
    private String messageContent;

    /**
     * 消息体类全路径
     */
    private String messageClass;

    /**
     * RocketMQ 消息 ID
     */
    private String messageId;

    /**
     * 可消费标识
     * @ext 0-不可消费, 1-可消费
     */
    private CommonEnum.YesOrNo canConsume;

    /**
     * 发送次数
     */
    private Integer sendCount;

    /**
     * 发送时间
     */
    private LocalDateTime sendTime;

    /**
     * RocketMQ 延迟级别
     *
     * <p>取值见 {@link MQEnum.DelayTimeLevel}, 落库与 JSON 均为 1-18 的级别码</p>
     */
    private MQEnum.DelayTimeLevel delayTimeLevel;

    /**
     * 是否可以重试
     *
     * @param maxRetryCount 最大重试次数
     * @return 是否可重试
     */
    public boolean canRetry(int maxRetryCount) {
        return this.sendCount != null && this.sendCount < maxRetryCount;
    }
}
