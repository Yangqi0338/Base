package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * SKU 库存扣减明细
 *
 * @author KC
 */
@Data
public class SkuStockDeductItem implements Serializable {

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * SPU ID（冗余，供库存变更事件携带）
     */
    private Long spuId;

    /**
     * 扣减数量（正整数）
     */
    private Integer quantity;
}
