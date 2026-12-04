package com.newzkl.platform.base.biz.order.model.wx;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 微信侧支付单(get_order_list 返回项)
 *
 * @author KC
 */
@Data
public class WxPaidOrder {

    /**
     * 微信支付单号
     */
    private String transactionId;

    /**
     * 实付金额(分)
     */
    private Long paidAmount;

    /**
     * 微信订单状态: 1 待发货, 2 已发货, 3 确认收货, 4 交易完成, 5 已退款, 6 资金待结算
     */
    private Integer orderState;
}
