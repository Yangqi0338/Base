package com.newzkl.platform.base.common.core.mq.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.handler.RawJsonStringTypeHandler;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.DefaultValue;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;

/**
 * 本地消息实体
 *
 * @author fang
 */
@Data
@TableName("local_message")
@EqualsAndHashCode(callSuper = true)
public class LocalMessageDO extends BaseDO {

    /**
     * 消息主题
     */
    @NotNull
    @Index
    @Size(max = 50)
    private String topic;

    /**
     * 消息标签
     */
    @NotNull
    @Index
    @Size(max = 255)
    private String tag;

    /**
     * 外部唯一键
     * @ext 用于延迟消息唤醒
     */
    @Size(max = 255)
    private String outKey;

    /**
     * 发送状态
     */
    @NotNull
    @Index
    private MQEnum.SendState sendState;

    /**
     * 消息体
     */
    @NotNull
    @JsonSerializable(typeHandler = RawJsonStringTypeHandler.class)
    private String messageContent;

    /**
     * 消息体类全路径
     */
    @NotNull
    private String messageClass;

    /**
     * RocketMQ 消息 ID
     */
    @Size(max = 50)
    private String messageId;

    /**
     * 可消费标识
     * @ext 0-不可消费, 1-可消费
     */
    @DefaultValue("0")
    @NotNull
    private CommonEnum.YesOrNo canConsume;

    /**
     * 发送次数
     */
    @DefaultValue("0")
    @NotNull
    private Integer sendCount;

    /**
     * 发送时间
     */
    private LocalDateTime sendTime;

    /**
     * RocketMQ 延迟级别, 空表示不延迟
     *
     * <p>落库以便补偿任务按原延迟级别重发, 避免延迟消息失败后立即重投导致提前执行;
     * 级别码由 {@link MQEnum.DelayTimeLevel} 的 {@code @EnumValue} 映射, 列值 1-18 不变</p>
     */
    private MQEnum.DelayTimeLevel delayTimeLevel;

}
