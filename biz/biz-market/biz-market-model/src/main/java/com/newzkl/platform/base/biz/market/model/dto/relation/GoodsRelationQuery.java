package com.newzkl.platform.base.biz.market.model.dto.relation;

import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * @author niu
 * @description: 查询商品列表请求对象
 * @date 2023/12/6 15:26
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
