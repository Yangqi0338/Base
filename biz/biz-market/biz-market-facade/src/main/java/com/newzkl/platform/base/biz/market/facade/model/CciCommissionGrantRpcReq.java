package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * CCI 分佣发放入参
 *
 * <p>订单支付成功链路同步触发的分佣预建请求, 与支付完成事件消费者同一发放口径</p>
 *
 * @author noah
 */
@Data
public class CciCommissionGrantRpcReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 订单ID
     * @ext order 主键, 分佣发放按此关联订单与快照
     */
    private Long orderId;

    /**
     * 构建发放请求
     *
     * @param orderId 订单ID
     * @return 发放请求
     */
    public static CciCommissionGrantRpcReq of(Long orderId) {
        CciCommissionGrantRpcReq req = new CciCommissionGrantRpcReq();
        req.setOrderId(orderId);
        return req;
    }
}
