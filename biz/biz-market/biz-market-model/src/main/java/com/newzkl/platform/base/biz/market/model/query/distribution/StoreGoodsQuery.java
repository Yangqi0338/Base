package com.newzkl.platform.base.biz.market.model.query.distribution;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * @author 铺货列表
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class StoreGoodsQuery extends BizPageQuery {

    /**
     * 状态
     *
     * @ext 0：下架 1：上架
     */
    private List<StoreGoodsEnum.State> stateList;

    public void setState(StoreGoodsEnum.State state){
        this.stateList = doWrapperList(stateList, state);
    }

    /**
     * 状态 (排除)
     *
     * @ext 0：下架 1：上架
     */
    private StoreGoodsEnum.State stateNot;

    /**
     * 数据类型
     *
     * @ext 0：商品 1：sku
     */
    private StoreGoodsEnum.Type dataType;

    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * spu.id (原 goodsId 语义)
     */
    private Long spuId;

    /**
     * 渠道商id
     */
    private Long channelId;

    /**
     * 零售价左
     */
    private Money sellPriceL;

    /**
     * 零售价右
     */
    private Money sellPriceR;

    /**
     * 门店名称
     */
    private String storeName;

    /**
     * 上架时间左
     */
    private String upTimeL;

    /**
     * 上架时间右
     */
    private String upTimeR;

    /**
     * 关联skuId
     */
    private Long skuId;

    /**
     * 商品id集合
     */
    private List<Long> goodsIds;

    public void setGoodsId(Long goodsId){
        this.goodsIds = doWrapperList(goodsIds, goodsId);
    }

    /**
     * 门店id集合
     */
    private List<Long> storeIds;

    public void setStoreId(Long storeId){
        this.storeIds = doWrapperList(storeIds, storeId);
    }

    /**
     * 分类id
     */
    private Long categoryId;
    /**
     * 是否推荐
     */
    private Boolean isRecommended;
    /**
     * 销量
     */
    private Integer sellNum;

}