package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 按订单ID操作入会礼包订单入参
 *
 * <p>查询订单与支付成功回写共用</p>
 *
 * @author KC
 */
@Data
public class PackOrderRpcQuery implements Serializable {

    /**
     * 礼包订单ID
     */
    private Long orderId;

    /**
     * 构造礼包订单入参
     *
     * @param orderId 礼包订单ID
     * @return 订单入参
     */
    public static PackOrderRpcQuery of(Long orderId) {
        PackOrderRpcQuery query = new PackOrderRpcQuery();
        query.setOrderId(orderId);
        return query;
    }
}
