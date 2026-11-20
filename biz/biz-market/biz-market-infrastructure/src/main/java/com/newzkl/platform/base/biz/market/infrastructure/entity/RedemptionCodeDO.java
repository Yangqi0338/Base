package com.newzkl.platform.base.biz.market.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.time.LocalDateTime;

/**
 * 兑换码券码(redemption_code)持久化对象
 *
 * <p>生成时不绑定账号与手机号; 核销成功后才写入使用账号、手机号与时间</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(autoResultMap = true)
@TableIndexes({
        // 券码全局唯一, 逻辑删除置 NULL 以便唯一约束在删除后失效
        @TableIndex(name = "uk_code", type = IndexTypeEnum.UNIQUE, fields = {"code", "delFlag"}),
        // 批次下按状态分页与统计
        @TableIndex(name = "idx_batch_state", fields = {"batchId", "state"}),
        // 批次 + 账号统计单账号已用数量
        @TableIndex(name = "idx_batch_account", fields = {"batchId", "usedAccountId"})
})
public class RedemptionCodeDO extends BaseDO {

    /**
     * 批次ID
     */
    private Long batchId;

    /**
     * 券码
     */
    private String code;

    /**
     * 券码状态
     */
    private RedemptionCodeEnum.CodeState state;

    /**
     * 使用账号ID
     */
    private Long usedAccountId;

    /**
     * 使用手机号
     */
    private String usedPhone;

    /**
     * 使用时间
     */
    private LocalDateTime usedTime;
}
