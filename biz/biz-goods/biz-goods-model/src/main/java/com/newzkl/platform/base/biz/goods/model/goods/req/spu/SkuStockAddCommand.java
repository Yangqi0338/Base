package com.newzkl.platform.base.biz.goods.model.goods.req.spu;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * SKU 追加库存命令
 *
 * <p>仅供应商角色可调用；会订货等三方货盘商品库存由 API 同步，不走此接口</p>
 *
 * @author KC
 */
@Data
public class SkuStockAddCommand {

    /**
     * SKU ID
     */
    @NotNull
    private Long skuId;

    /**
     * 追加数量（正整数）
     */
    @NotNull
    @Min(1)
    private Integer quantity;
}
