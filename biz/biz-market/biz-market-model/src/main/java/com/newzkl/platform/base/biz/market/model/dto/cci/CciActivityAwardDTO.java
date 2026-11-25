package com.newzkl.platform.base.biz.market.model.dto.cci;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * CCI 分销活动奖励配置领域对象 (一行一代际)
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityAwardDTO extends BaseDTO {

    /**
     * 活动ID
     */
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
    private BigDecimal commissionRate;

    /**
     * CCI 奖励个数
     * @ext 与现金 1:1 计价的固定奖励个数
     */
    private Money cciAmount;
}
