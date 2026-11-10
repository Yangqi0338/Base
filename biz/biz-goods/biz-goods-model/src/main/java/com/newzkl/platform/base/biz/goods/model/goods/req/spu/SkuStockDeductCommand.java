package com.newzkl.platform.base.biz.goods.model.goods.req.spu;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SKU 库存扣减命令（单行）
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SkuStockDeductCommand {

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
