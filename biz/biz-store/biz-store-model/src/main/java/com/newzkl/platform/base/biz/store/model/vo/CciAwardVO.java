package com.newzkl.platform.base.biz.store.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * CCI 活动商品展示奖励
 *
 * <p>铺货详情页 CCI 与佣金 (金豆余额) 角标, 计算口径与活动专区商品卡一致</p>
 *
 * @author noah
 */
@Data
public class CciAwardVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 是否可展示奖励
     * @ext 活动不可用/商品不在活动有效商品集内/无第一代奖励配置时为 false
     */
    private boolean usable;

    /**
     * CCI 奖励个数
     * @ext 第一代奖励配置的固定 cciAmount, 不随商品金额浮动, 与下单发放口径一致
     */
    private Money cciAmount;

    /**
     * 佣金金额 (金豆余额)
     * @ext 商品销售价 × 第一代奖励配置佣金比例 / 100, 与余额发放口径一致
     */
    private Money commissionAmount;
}
