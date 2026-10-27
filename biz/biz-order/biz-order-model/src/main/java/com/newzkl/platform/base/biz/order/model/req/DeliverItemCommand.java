package com.newzkl.platform.base.biz.order.model.req;

import lombok.Data;

/**
 * @author KC
 * 
 * @date
 */
@Data
public class DeliverItemCommand {
    /**
     * SKU_ID
     */
    private Long skuId;
    /**
     * 发货数量
     */
    private Integer count;
}
