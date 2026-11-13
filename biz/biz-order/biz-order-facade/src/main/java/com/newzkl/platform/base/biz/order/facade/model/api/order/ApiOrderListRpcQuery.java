package com.newzkl.platform.base.biz.order.facade.model.api.order;

import lombok.Data;

import java.io.Serializable;

/**
 * API-订单列表 RPC 查询
 *
 * <p>包装鉴权上下文渠道商ID与 HTTP 绑定的列表查询参数</p>
 *
 * @author KC
 */
@Data
public class ApiOrderListRpcQuery implements Serializable {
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
     * 订单列表查询参数
     */
    private ApiOrderReq req;

    /**
     * 构造API-订单列表 RPC 查询
     *
     * @param channelId 渠道商账号ID
     * @param req       订单列表查询参数
     * @return API-订单列表 RPC 查询
     */
    public static ApiOrderListRpcQuery of(Long channelId, ApiOrderReq req) {
        ApiOrderListRpcQuery param = new ApiOrderListRpcQuery();
        param.setChannelId(channelId);
        param.setReq(req);
        return param;
    }
}
