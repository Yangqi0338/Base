package com.newzkl.platform.base.biz.order.facade.model.api.refund;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * API-售后列表 RPC 查询
 *
 * <p>包装鉴权上下文渠道商ID与 HTTP 绑定的售后列表查询参数</p>
 *
 * @author KC
 */
@Data
public class ApiRefundListRpcQuery implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 售后列表查询参数
     */
    @NotNull(message = "售后列表查询参数不能为空")
    private ApiRefundReq req;

    /**
     * 构造API-售后列表 RPC 查询
     *
     * @param channelId 渠道商账号ID
     * @param req       售后列表查询参数
     * @return API-售后列表 RPC 查询
     */
    public static ApiRefundListRpcQuery of(Long channelId, ApiRefundReq req) {
        ApiRefundListRpcQuery param = new ApiRefundListRpcQuery();
        param.setChannelId(channelId);
        param.setReq(req);
        return param;
    }
}
