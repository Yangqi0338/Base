package com.newzkl.platform.base.biz.order.facade.model.api.refund;

import lombok.Data;

import java.io.Serializable;

/**
 * API-售后详情 RPC 查询
 *
 * <p>按售后单ID查询售后详情</p>
 *
 * @author KC
 */
@Data
public class ApiRefundDetailRpcQuery implements Serializable {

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
     * 构造API-售后详情 RPC 查询
     *
     * @param channelId 渠道商账号ID
     * @param refundId  售后单ID
     * @return API-售后详情 RPC 查询
     */
    public static ApiRefundDetailRpcQuery of(Long channelId, Long refundId) {
        ApiRefundDetailRpcQuery param = new ApiRefundDetailRpcQuery();
        param.setChannelId(channelId);
        param.setRefundId(refundId);
        return param;
    }
}
