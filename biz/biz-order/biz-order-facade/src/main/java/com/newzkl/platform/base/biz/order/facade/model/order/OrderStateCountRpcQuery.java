package com.newzkl.platform.base.biz.order.facade.model.order;

import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.Collection;

/**
 * 订单状态计数 RPC 查询
 *
 * <p>按归属渠道商对指定订单状态批量计数</p>
 *
 * @author KC
 */
@Data
public class OrderStateCountRpcQuery implements Serializable {

    /**
     * 归属渠道商账号ID
     */
    private Long channelId;

    /**
     * 需计数的订单状态集
     */
    private Collection<OrderEnum.State> orderStates;

    /**
     * 构造订单状态计数 RPC 查询
     *
     * @param channelId   归属渠道商账号ID
     * @param orderStates 需计数的订单状态集
     * @return 订单状态计数 RPC 查询
     */
    public static OrderStateCountRpcQuery of(Long channelId, Collection<OrderEnum.State> orderStates) {
        OrderStateCountRpcQuery param = new OrderStateCountRpcQuery();
        param.setChannelId(channelId);
        param.setOrderStates(orderStates);
        return param;
    }
}
