package com.newzkl.platform.base.biz.order.facade.model.api.refund;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * API-退货地址 RPC 查询
 *
 * <p>包装鉴权上下文渠道商ID与 HTTP 绑定的退货地址查询参数</p>
 *
 * @author KC
 */
@Data
public class ApiRefundFreightAddressRpcQuery implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 退货地址查询参数
     */
    @NotNull(message = "退货地址查询参数不能为空")
    private ApiFreightAddressReq req;

    /**
     * 构造API-退货地址 RPC 查询
     *
     * @param channelId 渠道商账号ID
     * @param req       退货地址查询参数
     * @return API-退货地址 RPC 查询
     */
    public static ApiRefundFreightAddressRpcQuery of(Long channelId, ApiFreightAddressReq req) {
        ApiRefundFreightAddressRpcQuery param = new ApiRefundFreightAddressRpcQuery();
        param.setChannelId(channelId);
        param.setReq(req);
        return param;
    }
}
