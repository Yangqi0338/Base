package com.newzkl.platform.base.biz.store.model.vo;

import cn.hutool.core.util.NumberUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author niu
 * @description: 铺货商品列表返回对象
 * @date 2024/4/2 16:33
 */
@Data
public class StoreGoodsRes extends BaseRes {

    /**
     * 商品id
     */
    private Long goodsId;

    /**
     * spu.id
     */
    private Long spuId;
    /**
     * skuId
     */
    private Long skuId;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 市场id
     */
    private Long marketId;

    /**
     * 选品来源
     */
    private StoreGoodsEnum.Source source;

    /**
     * 售价
     */
    private Integer sellPrice;

    /**
     * 市场价
     */
    private Integer marketPrice;

    /**
     * 虚拟销量
     */
    @JsonIgnore
    private Integer virtualSaleNum;

    /**
     * 销量
     */
    private Integer sellNum;
    public Integer getSellNum() {
        return NumberUtil.add(sellNum, virtualSaleNum).intValue();
    }

    /**
     * 状态
     */
    private StoreGoodsEnum.State state;

    /**
     * 商品信息
     */
    @JsonUnwrapped
    private StoreGoodsInfo goodsInfo;

    /**
     * 零售价
     */
    private Money unitPrice;

    /**
     * 供货价
     */
    private Money supplierPrice;

    /**
     * 上架时间
     */
    private LocalDateTime upTime;

    /**
     * SKU ID集合
     */
    private List<Long> skuIds;

    /**
     * 门店名称
     */
    private String storeName;

    /**
     * 门店Id
     */
    private Long storeId;

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 渠道商名称
     */
    private String channelName;

    /**
     * 品牌ID
     */
    private Long brandId;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 分类名称
     */
    private String categoryName;
}
