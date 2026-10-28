package com.newzkl.platform.base.biz.store.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 铺货VO
 */
@Data
public class DistributionRandomVO {
    /** 主键ID */
    private Long id;

    /**
     * skuId
     */
    private Long skuId;

    /**
     * 商品id
     */
    private Long goodsId;

    /**
     * 商品编码 (spu.code)
     */
    private String spuCode;

    /**
     * 销售价
     */
    private Money sellPrice;

    /**
     * 销量
     */
    private Integer sellNum;

    /**
     * 门店id
     */
    private Long storeId;

    /**
     * 门店名称
     */
    private String storeName;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品图片
     */
    private String img;

}
