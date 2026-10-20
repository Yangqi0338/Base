package com.newzkl.platform.base.biz.market.model.dto.relation;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
     * 设置目标id (单值)
     *
     * <p>MARKET_GOODS 为 spu.id, MARKET_CHANNEL 为渠道商账号id; 写入 {@link #goodsIdList},
     * 对应 target_id 条件。</p>
     *
     * @param targetId 目标id
     */
    public void setTargetId(Long targetId) {
        this.goodsIdList = doWrapperList(this.goodsIdList, targetId);
    }

    /**
     * 设置目标id集合
     *
     * <p>MARKET_GOODS 为 spu.id 集合, MARKET_CHANNEL 为渠道商账号id集合; 写入 {@link #goodsIdList},
     * 对应 target_id 条件。</p>
     *
     * @param targetIdList 目标id集合
     */
    public void setTargetIdList(List<Long> targetIdList) {
        this.goodsIdList = targetIdList;
    }

    /**
     * 是否追加 id 排序
     *
     * <p>null / true 时沿用 timeSort 规则 (默认 id 降序); false 时不追加排序,
     * 供原无排序的按 targetId / marketIdList 查询复用同一 getLw 并保持旧 SQL 一致。
     * 仅供内部构造查询条件, 不参与接口入参绑定。</p>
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
