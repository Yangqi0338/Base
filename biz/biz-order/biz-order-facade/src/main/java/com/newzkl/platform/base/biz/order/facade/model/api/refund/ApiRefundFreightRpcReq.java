package com.newzkl.platform.base.biz.order.facade.model.api.refund;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * API-提交退货物流 RPC 入参
 *
 * <p>包装鉴权上下文渠道商ID与 HTTP 绑定的退货物流参数</p>
 *
 * @author KC
 */
@Data
public class ApiRefundFreightRpcReq implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 退货物流参数
     */
    @NotNull(message = "退货物流参数不能为空")
    private ApiRefundFreightReq req;

    /**
     * 构造API-提交退货物流 RPC 入参
     *
     * @param channelId 渠道商账号ID
     * @param req       退货物流参数
     * @return API-提交退货物流 RPC 入参
     */
    public static ApiRefundFreightRpcReq of(Long channelId, ApiRefundFreightReq req) {
        ApiRefundFreightRpcReq param = new ApiRefundFreightRpcReq();
        param.setChannelId(channelId);
        param.setReq(req);
        return param;
    }
}
