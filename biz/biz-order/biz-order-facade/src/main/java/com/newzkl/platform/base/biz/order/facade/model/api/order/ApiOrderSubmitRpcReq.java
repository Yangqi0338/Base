package com.newzkl.platform.base.biz.order.facade.model.api.order;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * API-订单创建 RPC 入参
 *
 * <p>包装鉴权上下文渠道商ID与 HTTP 绑定的下单参数, 渠道商ID不进入下单参数以防伪造</p>
 *
 * @author KC
 */
@Data
public class ApiOrderSubmitRpcReq implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 下单参数
     */
    @NotNull(message = "下单参数不能为空")
    private ApiOrderSubmitReq req;

    /**
     * 构造API-订单创建 RPC 入参
     *
     * @param channelId 渠道商账号ID
     * @param req       下单参数
     * @return API-订单创建 RPC 入参
     */
    public static ApiOrderSubmitRpcReq of(Long channelId, ApiOrderSubmitReq req) {
        ApiOrderSubmitRpcReq param = new ApiOrderSubmitRpcReq();
        param.setChannelId(channelId);
        param.setReq(req);
        return param;
    }
}
