package com.newzkl.platform.base.biz.order.model.wx;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 微信支付单反查条件
 *
 * @author KC
 */
@Data
public class WxPaidOrderQuery {

    /**
     * 支付者 openid
     */
    private String openid;

    /**
     * 支付时间下界(含)
     */
    private LocalDateTime payTimeBegin;

    /**
     * 支付时间上界(含)
     */
    private LocalDateTime payTimeEnd;

    /**
     * 微信订单状态: 1 待发货, 2 已发货
     */
    private Integer orderState;
}
