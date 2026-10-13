package com.newzkl.platform.base.common.core.mq.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.DefaultValue;

import java.time.LocalDateTime;

/**
 * 本地消息消费组处理记录实体
 */
@Data
@TableName("local_message_consumer")
@EqualsAndHashCode(callSuper = true)
@TableIndexes({
        @TableIndex(name = "key", type = IndexTypeEnum.UNIQUE, fields = {"localMessageId", "consumerGroup", "delFlag"})
})
public class LocalMessageConsumerDO extends BaseDO {

    /**
     * 本地消息标识
     */
    @NotNull
    private Long localMessageId;

    /**
     * 消费组标识
     */
    @NotNull
    @Size(max = 255)
    private String consumerGroup;

    /**
     * 消费状态
     */
    @NotNull
    private MQEnum.ConsumeState consumeState;

    /**
     * 最近消费时间
     */
    private LocalDateTime consumeTime;

    /**
     * 最近消费错误
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String consumeErrorMsg;

    /**
     * 消费错误次数
     */
    @DefaultValue("0")
    @NotNull
    private Integer consumeErrorCount;
}
