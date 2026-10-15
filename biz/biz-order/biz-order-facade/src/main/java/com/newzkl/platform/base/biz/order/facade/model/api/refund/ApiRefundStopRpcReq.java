package com.newzkl.platform.base.biz.order.facade.model.api.refund;

import lombok.Data;

import java.io.Serializable;

/**
 * API-售后撤销 RPC 入参
 *
 * <p>渠道商撤销指定售后单</p>
 *
 * @author KC
 */
@Data
public class ApiRefundStopRpcReq implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 售后单ID
     */
    private Long refundId;

    /**
     * 构造API-售后撤销 RPC 入参
     *
     * @param channelId 渠道商账号ID
     * @param refundId  售后单ID
     * @return API-售后撤销 RPC 入参
     */
    public static ApiRefundStopRpcReq of(Long channelId, Long refundId) {
        ApiRefundStopRpcReq param = new ApiRefundStopRpcReq();
        param.setChannelId(channelId);
        param.setRefundId(refundId);
        return param;
    }
}
