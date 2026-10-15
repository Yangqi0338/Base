package com.newzkl.platform.base.biz.order.facade.model.order;

import lombok.Data;

import java.io.Serializable;

/**
 * 交易单关系 RPC 查询
 *
 * <p>按交易单号与 SPU 查询交易单关系</p>
 *
 * @author KC
 */
@Data
public class OrderRelationRpcQuery implements Serializable {

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 构造交易单关系 RPC 查询
     *
     * @param orderNo 交易单号
     * @param spuId   SPU ID
     * @return 交易单关系 RPC 查询
     */
    public static OrderRelationRpcQuery of(String orderNo, Long spuId) {
        OrderRelationRpcQuery param = new OrderRelationRpcQuery();
        param.setOrderNo(orderNo);
        param.setSpuId(spuId);
        return param;
    }
}
