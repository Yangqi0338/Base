package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单 SKU 快照信息
 * <p>
 * SpuOrder 层裁撤后, 商品(SPU)/规格(SKU)冗余信息内嵌进 SkuOrder
 */
@Data
public class OrderSkuInfo implements Serializable {

    /**
     * SKU id
     */
    private Long id;

    /**
     * SKU 名称
     */
    private String name;

    /**
     * 供应商名称
     */
    private String supplierName;

    /**
     * SKU 图片
     */
    private String img;

    /**
     * SKU 销售属性(JSON)
     */
    private String saleAttribute;

    /**
     * SKU 重量(千克)
     */
    private BigDecimal weight;

    /**
     * SKU 体积(m3)
     */
    private BigDecimal volume;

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

    /**
     * 外部Id
     */
    private String outId;
}
