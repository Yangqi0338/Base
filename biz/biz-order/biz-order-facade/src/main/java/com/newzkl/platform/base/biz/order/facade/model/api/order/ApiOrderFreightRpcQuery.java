package com.newzkl.platform.base.biz.order.facade.model.api.order;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * API-订单运费 RPC 查询
 *
 * <p>包装鉴权上下文渠道商ID与 HTTP 绑定的运费计算参数</p>
 *
 * @author KC
 */
@Data
public class ApiOrderFreightRpcQuery implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 运费计算参数
     */
    @NotNull(message = "运费计算参数不能为空")
    private ApiOrderFreightReq req;

    /**
     * 构造API-订单运费 RPC 查询
     *
     * @param channelId 渠道商账号ID
     * @param req       运费计算参数
     * @return API-订单运费 RPC 查询
     */
    public static ApiOrderFreightRpcQuery of(Long channelId, ApiOrderFreightReq req) {
        ApiOrderFreightRpcQuery param = new ApiOrderFreightRpcQuery();
        param.setChannelId(channelId);
        param.setReq(req);
        return param;
    }
}
