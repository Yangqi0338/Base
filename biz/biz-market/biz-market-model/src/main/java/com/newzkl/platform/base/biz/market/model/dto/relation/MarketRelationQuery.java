package com.newzkl.platform.base.biz.market.model.dto.relation;

import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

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
public class MarketRelationQuery extends PageQuery {
    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 用户名
     */
    private String userName;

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
     * 目标 id集合
     */
    private List<Long> targetIdList;
    public void setGoodsId(Long goodsId){
        targetIdList = doWrapperList(targetIdList, goodsId);
    }
    public void setTargetId(Long targetId) {
        this.targetIdList = doWrapperList(this.targetIdList, targetId);
    }
    public void setGoodsIdList(List<Long> goodsIdList) {
        this.targetIdList = goodsIdList;
    }

    /**
     * 关系类型
     */
    private GoodsRelationEnum.GoodsRelation relationType;

    /**
     * 销售价左
     */
    private Integer salePriceL;

    /**
     * 销售价右
     */
    private Integer salePriceR;

    /**
     * 市场关系排序方案
     *
     * <p>{@code market_relation} 单表查询只覆盖本表列; 需要按 SPU 价格/利润排序时
     * 改用承载 spu join 的 XML 查询与其排序编码</p>
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序, 主键倒序
         */
        DEFAULT(-1, "id", "DESC");

        /**
         * 排序编码
         */
        private final Integer code;

        /**
         * 排序字段, 多字段逗号分隔
         */
        private final String field;

        /**
         * 排序方向, 多字段逗号分隔
         */
        private final String mode;
    }
}
