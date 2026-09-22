package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * SKU 下单快照信息
 * <p>
 * SpuOrder 层裁撤后, 商品(SPU)/规格(SKU)冗余信息内嵌进 SkuOrder, 以 JSON 列持久化
 */
@Data
public class OrderSkuInfo implements Serializable {

    /**
     * SPU id
     */
    private Long spuId;

    /**
     * SPU 名称
     */
    private String spuName;

    /**
     * SPU 主图
     */
    private String spuImg;

    /**
     * SKU id
     */
    private Long skuId;

    /**
     * SKU 名称
     */
    private String skuName;

    /**
     * SKU 图片
     */
    private String skuImg;

    /**
     * SKU 销售属性(JSON)
     */
    private String skuSaleAttribute;

    /**
     * SKU 重量(千克)
     */
    private Double skuWeight;

    /**
     * SKU 体积(m3)
     */
    private Double skuVolume;

    /**
     * SKU 供货价
     */
    private Money supplierPrice;

    /**
     * SKU 采购价
     */
    private Money salePrice;

    /**
     * SKU 铺货价
     */
    private Money storePrice;
}
