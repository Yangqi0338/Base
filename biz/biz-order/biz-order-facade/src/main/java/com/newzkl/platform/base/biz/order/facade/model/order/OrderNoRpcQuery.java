package com.newzkl.platform.base.biz.order.facade.model.order;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 按交易单号批量查询 RPC 查询
 *
 * <p>交易单号反查订单主键</p>
 *
 * @author KC
 */
@Data
public class OrderNoRpcQuery implements Serializable {

    /**
     * 交易单号列表
     */
    private List<String> orderNoList;

    /**
     * 构造按交易单号批量查询 RPC 查询
     *
     * @param orderNoList 交易单号列表
     * @return 按交易单号批量查询 RPC 查询
     */
    public static OrderNoRpcQuery of(List<String> orderNoList) {
        OrderNoRpcQuery param = new OrderNoRpcQuery();
        param.setOrderNoList(orderNoList);
        return param;
    }
}
