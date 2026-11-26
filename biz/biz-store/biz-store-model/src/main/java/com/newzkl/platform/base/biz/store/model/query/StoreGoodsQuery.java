package com.newzkl.platform.base.biz.store.model.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;

/**
 * @author 铺货列表
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class StoreGoodsQuery extends BizPageQuery {

    /**
     * 状态
     */
    private List<StoreGoodsEnum.State> stateList;

    public void setState(StoreGoodsEnum.State state){
        this.stateList = doWrapperList(stateList, state);
    }

    /**
     * 下架子状态
     */
    private List<StoreGoodsEnum.SubState> subStateList;

    public void setSubState(StoreGoodsEnum.SubState subState) {
        this.subStateList = doWrapperList(subStateList, subState);
    }

    /**
     * 状态 (排除)
     */
    private StoreGoodsEnum.State stateNot;

    /**
     * 数据类型
     */
    private StoreGoodsEnum.Type dataType;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品编码 (精确匹配, 冗余列 spu_code)
     */
    private String spuCode;

    /**
     * 商品ID
     */
    private List<Long> spuIdList;
    public void setSpuId(Long spuId) {
        this.spuIdList = doWrapperList(spuIdList, spuId);
    }

    /**
     * 渠道商id
     */
    private Long channelId;

    /**
     * 市场id
     */
    private Long marketId;

    /**
     * 零售价
     */
    private Money[] sellPrice;

    /**
     * 零售价
     */
    private Money[] supplierPrice;

    /**
     * 上架时间
     */
    private String[] upTime;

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
    private List<Long> categoryIdList;
    public void setCategoryId(Long categoryId){
        this.categoryIdList = doWrapperList(categoryIdList, categoryId);
    }
    /**
     * 是否推荐
     */
    private CommonEnum.YesOrNo isRecommended;
    /**
     * 销量
     */
    private Integer sellNum;

    /**
     * 供应商账号ID集合
     *
     * <p>store_goods 不落供应商列, 由 domain 直接经商品域收敛为商品ID集合过滤;
     * 到达仓储层时该字段已清空, 不参与 SQL 条件</p>
     */
    private List<Long> supplierIdList;

    public void setSupplierId(Long supplierId) {
        this.supplierIdList = doWrapperList(supplierIdList, supplierId);
    }

    @AllArgsConstructor
    @Getter
    public enum StoreGoodsSort implements SortField {
        UP_TIME(1, "(up_time IS NULL, up_time)"),
        SELL_AMOUNT(2, "(sell_num * sell_price)"),
        SELL_NUM(3, "sell_num"),
        SUPPLIER_PRICE(4, "supplier_price"),
        ;

        private final Integer code;
        private final String field;
    }

}