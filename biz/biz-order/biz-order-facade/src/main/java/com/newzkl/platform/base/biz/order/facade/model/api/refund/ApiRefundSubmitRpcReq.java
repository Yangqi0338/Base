package com.newzkl.platform.base.biz.order.facade.model.api.refund;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * API-售后申请 RPC 入参
 *
 * <p>包装鉴权上下文渠道商ID与 HTTP 绑定的售后申请参数, 渠道商ID不进入售后申请参数以防伪造</p>
 *
 * @author KC
 */
@Data
public class ApiRefundSubmitRpcReq implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 售后申请参数
     */
    @NotNull(message = "售后申请参数不能为空")
    private ApiRefundSubmitReq req;

    /**
     * 构造API-售后申请 RPC 入参
     *
     * @param channelId 渠道商账号ID
     * @param req       售后申请参数
     * @return API-售后申请 RPC 入参
     */
    public static ApiRefundSubmitRpcReq of(Long channelId, ApiRefundSubmitReq req) {
        ApiRefundSubmitRpcReq param = new ApiRefundSubmitRpcReq();
        param.setChannelId(channelId);
        param.setReq(req);
        return param;
    }
}
