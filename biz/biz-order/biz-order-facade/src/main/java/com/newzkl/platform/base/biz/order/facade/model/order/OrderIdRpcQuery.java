package com.newzkl.platform.base.biz.order.facade.model.order;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 按订单主键批量查询 RPC 查询
 *
 * <p>订单主键反查交易单号、归属渠道商共用</p>
 *
 * @author KC
 */
@Data
public class OrderIdRpcQuery implements Serializable {

    /**
     * 订单主键列表
     */
    private List<Long> orderIdList;

    /**
     * 构造按订单主键批量查询 RPC 查询
     *
     * @param orderIdList 订单主键列表
     * @return 按订单主键批量查询 RPC 查询
     */
    public static OrderIdRpcQuery of(List<Long> orderIdList) {
        OrderIdRpcQuery param = new OrderIdRpcQuery();
        param.setOrderIdList(orderIdList);
        return param;
    }
}
