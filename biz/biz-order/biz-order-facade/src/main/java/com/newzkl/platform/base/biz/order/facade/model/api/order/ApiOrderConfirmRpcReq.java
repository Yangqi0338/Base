package com.newzkl.platform.base.biz.order.facade.model.api.order;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * API-订单确认收货 RPC 入参
 *
 * <p>包装鉴权上下文渠道商ID与 HTTP 绑定的确认收货参数</p>
 *
 * @author KC
 */
@Data
public class ApiOrderConfirmRpcReq implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 确认收货参数
     */
    @NotNull(message = "确认收货参数不能为空")
    private ApiOrderConfirmReq req;

    /**
     * 构造API-订单确认收货 RPC 入参
     *
     * @param channelId 渠道商账号ID
     * @param req       确认收货参数
     * @return API-订单确认收货 RPC 入参
     */
    public static ApiOrderConfirmRpcReq of(Long channelId, ApiOrderConfirmReq req) {
        ApiOrderConfirmRpcReq param = new ApiOrderConfirmRpcReq();
        param.setChannelId(channelId);
        param.setReq(req);
        return param;
    }
}
