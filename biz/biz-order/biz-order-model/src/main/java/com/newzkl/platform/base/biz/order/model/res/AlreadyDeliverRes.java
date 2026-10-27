package com.newzkl.platform.base.biz.order.model.res;

import lombok.Data;

/**
 * @author KC
 *  订单商品发货信息
 * @date
 */
@Data
public class AlreadyDeliverRes {
    /**
     * SkuID
     */
    private Long skuId;
    /**
     * 购买数量
     */
    private Integer count;
    /**
     * 发货数量
     */
    private Integer deliverCount;
    /**
     * 售后中数量
     */
    private Integer refundingCount;
    /**
     * 已退款数量
     */
    private Integer refundedCount;
}
