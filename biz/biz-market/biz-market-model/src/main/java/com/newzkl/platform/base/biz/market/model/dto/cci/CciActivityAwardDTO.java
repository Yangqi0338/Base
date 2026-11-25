package com.newzkl.platform.base.biz.market.model.dto.cci;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * CCI 分销活动奖励配置项
 *
 * <p>以 JSON 列存于 {@code cci_activity.awards}, 一代际一项, 随活动主档整体读写</p>
 *
 * @author noah
 */
@Data
public class CciActivityAwardDTO implements Serializable {

    private static final long serialVersionUID = 1L;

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
