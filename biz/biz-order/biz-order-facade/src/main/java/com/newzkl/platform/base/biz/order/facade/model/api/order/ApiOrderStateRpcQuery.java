package com.newzkl.platform.base.biz.order.facade.model.api.order;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * API-订单状态 RPC 查询
 *
 * <p>按外部订单号批量查询订单状态</p>
 *
 * @author KC
 */
@Data
public class ApiOrderStateRpcQuery implements Serializable {

    /**
     * 渠道商账号ID
     * @ext 取自鉴权上下文, 不来自 HTTP 入参
     */
    private Long channelId;

    /**
     * 外部订单号列表
     */
    private List<String> outOrderNoList;

    /**
     * 构造API-订单状态 RPC 查询
     *
     * @param channelId      渠道商账号ID
     * @param outOrderNoList 外部订单号列表
     * @return API-订单状态 RPC 查询
     */
    public static ApiOrderStateRpcQuery of(Long channelId, List<String> outOrderNoList) {
        ApiOrderStateRpcQuery param = new ApiOrderStateRpcQuery();
        param.setChannelId(channelId);
        param.setOutOrderNoList(outOrderNoList);
        return param;
    }
}
