package com.newzkl.platform.base.biz.market.model.dto.relation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 查询商品列表请求对象
 *
 * @author niu
 * @description: 查询商品列表请求对象
 * @date
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class GoodsRelationQuery extends PageQuery {
    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 市场id
     */
    private List<Long> marketIdList;
    public void setMarketId(Long marketId){
        marketIdList = doWrapperList(marketIdList, marketId);
    }
    /**
     * 分类ID
     */
    private Long categoryId;
    /**
     * 商品id集合
     */
    private List<Long> goodsIdList;
    public void setGoodsId(Long goodsId){
        goodsIdList = doWrapperList(goodsIdList, goodsId);
    }

    /**
     * 设置目标id (单值)
     *
     * @param targetId 目标id
     */
    public void setTargetId(Long targetId) {
        this.goodsIdList = doWrapperList(this.goodsIdList, targetId);
    }

    /**
     * 设置目标id集合
     *
     * @param targetIdList 目标id集合
     */
    public void setTargetIdList(List<Long> targetIdList) {
        this.goodsIdList = targetIdList;
    }

    /**
     * 是否追加 id 排序
     */
    @JsonIgnore
    private Boolean idSortEnabled;
    /**
     * 关系类型
     */
    private GoodsRelationEnum.GoodsRelation relationType;

    /**
     * 商品上下架状态 : 2 上架 3 下架
     */
    private String spuState;
    /**
     * 时间排序 1 升序 2 降序
     */
    private Integer timeSort;
    /**
     * 价格排序 1 升序 2 降序
     */
    private Integer priceSort;
    /**
     * 利润排序 1 升序 2 降序
     */
    private Integer profitSort;
    /**
     * 销售价左
     */
    private Integer salePriceL;

    /**
     * 销售价右
     */
    private Integer salePriceR;

}
