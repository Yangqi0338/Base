package com.newzkl.platform.base.biz.order.facade.model.api.refund;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * API-售后状态 RPC 查询
 *
 * <p>按售后单ID批量查询售后状态</p>
 *
 * @author KC
 */
@Data
public class ApiRefundStateRpcQuery implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 售后单ID列表
     */
    private List<Long> refundIdList;

    /**
     * 构造API-售后状态 RPC 查询
     *
     * @param channelId    渠道商账号ID
     * @param refundIdList 售后单ID列表
     * @return API-售后状态 RPC 查询
     */
    public static ApiRefundStateRpcQuery of(Long channelId, List<Long> refundIdList) {
        ApiRefundStateRpcQuery param = new ApiRefundStateRpcQuery();
        param.setChannelId(channelId);
        param.setRefundIdList(refundIdList);
        return param;
    }
}
