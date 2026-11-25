package com.newzkl.platform.base.biz.market.infrastructure.entity.cci;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.math.BigDecimal;

/**
 * CCI 分销活动奖励配置 (一行一代际)
 *
 * <p>活动编辑整体替换 (按 activityId 删后插); 唯一键 activityId+generation 防重复配置</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_activity_generation", type = IndexTypeEnum.UNIQUE, fields = {"activityId", "generation", "delFlag"}),
})
public class CciActivityAwardDO extends BaseDO {

    /**
     * 活动ID
     */
    @Index
    private Long activityId;

    /**
     * 代际
     * @ext 0=下单人(自返奖励), 1=直接上级(直推奖), 2-4=间接上级(团队奖)
     */
    private Integer generation;

    /**
     * 等级名称
     */
    private String roleName;

    /**
     * 奖项名称
     */
    private String awardName;

    /**
     * 佣金比例 (%)
     * @ext 余额奖励 = 订单实付 × 比例 / 100
     */
    @ColumnType("decimal(5,2)")
    private BigDecimal commissionRate;

    /**
     * CCI 奖励个数
     * @ext 与现金 1:1 计价的固定奖励个数
     */
    private Money cciAmount;
}
