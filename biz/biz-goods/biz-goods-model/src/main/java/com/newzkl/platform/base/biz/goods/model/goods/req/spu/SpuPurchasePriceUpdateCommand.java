package com.newzkl.platform.base.biz.goods.model.goods.req.spu;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 平台采购价修改命令
 *
 * <p>仅提交发生变化的 SKU；未提交的 SKU 保持原价。{@code salePrice} 为项目统一
 * {@link Money} 金额值对象（按元解析），业务语义为渠道商向平台采购的价格。</p>
 *
 * @author KC
 */
@Data
public class SpuPurchasePriceUpdateCommand {

    /**
     * 商品主键
     */
    @NotNull(message = "spuId?")
    private Long spuId;

    /**
     * 本次修改的 SKU 采购价
     */
    @NotEmpty(message = "skuList?")
    @Valid
    private List<SkuPurchasePriceItem> skuList;

    /**
     * 单 SKU 采购价
     */
    @Data
    public static class SkuPurchasePriceItem {

        /**
         * SKU 主键
         */
        @NotNull(message = "skuId?")
        private Long skuId;

        /**
         * 采购价
         */
        @NotNull(message = "salePrice?")
        private Money salePrice;
    }
}
