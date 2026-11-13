package com.newzkl.platform.base.biz.order.facade.model.api.order;

import lombok.Data;

import java.io.Serializable;

/**
 * API-订单详情 RPC 查询
 *
 * <p>按外部订单号查询订单详情</p>
 *
 * @author KC
 */
@Data
public class ApiOrderDetailRpcQuery implements Serializable {
    /**
     * 可信调用方解析的当前有效身份
     */
    private Long viewerIdentityCode;

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 外部订单号
     */
    private String outOrderNo;

    /**
     * 构造API-订单详情 RPC 查询
     *
     * @param channelId  渠道商账号ID
     * @param outOrderNo 外部订单号
     * @return API-订单详情 RPC 查询
     */
    public static ApiOrderDetailRpcQuery of(Long channelId, String outOrderNo) {
        ApiOrderDetailRpcQuery param = new ApiOrderDetailRpcQuery();
        param.setChannelId(channelId);
        param.setOutOrderNo(outOrderNo);
        return param;
    }
}
