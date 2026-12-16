package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商结算请求 (facade 自带 model, 防腐: 金额 Integer 分)。
 *
 * @author KC
 */
@Data
public class ChannelSettleReq implements Serializable {

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 订单主键 (分润明细追溯)
     */
    private Long orderId;

    /**
     * 结算金额 (分)
     */
    private Money settleAmount;

    /**
     * 关联结算单号
     */
    private String joinSettleOrderNo;

    /**
     * 订单类型，用于区分会员订单与渠道商采购单
     */
    private OrderEnum.OrderType orderType;
}
