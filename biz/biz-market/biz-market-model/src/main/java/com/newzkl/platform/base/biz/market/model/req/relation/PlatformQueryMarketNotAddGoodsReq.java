package com.newzkl.platform.base.biz.market.model.req.relation;

import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

import java.util.List;

/**
 * 平台市场添加商品查询商品列表
 *
 * @author niu
 * @description: 平台市场添加商品查询商品列表
 * @date
 */
@Data
public class PlatformQueryMarketNotAddGoodsReq extends PageQuery {
    /**
     * 市场id
     */
    private Long marketId;
    /**
     * 市场id
     */
    private List<Long> marketIdList;
    /**
     * 销售价左
     */
    private Integer salePriceL;
    /**
     * 销售价右
     */
    private Integer salePriceR;

    /** 账户ID */
    private Long accountId;
    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 分类id
     */
    private Long categoryId;

    /**
     * 市场类型
     *
     * @ext GENERAL-普通市场，SPECIAL-专区; 候选枚举 {@link MarketEnum.MarketTypeEnum}
     */
    private String marketType;
    /**
     * 零售价左
     */
    private Integer unitPriceL;
    /**
     * 零售价右
     */
    private Integer unitPriceR;
    /**
     * 预估利润左
     */
    private Integer maxProfitL;
    /**
     * 预估利润右
     */
    private Integer maxProfitR;
    /**
     * 销量左
     */
    private Integer sellNumL;
    /**
     * 销量右
     */
    private Integer sellNumR;
    /** 是否选中 */
    private Integer choose;

    /**
     * 市场未选商品排序方案
     *
     * <p>字段取 {@code channelMarketNotSelectedGoodsList} 结果集别名</p>
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序, 主键倒序
         */
        DEFAULT(-1, "id", "DESC"),
        /**
         * 主键
         */
        ID(1, "id", null),
        /**
         * 销售价
         */
        SALE_PRICE(2, "salePriceBegan", null),
        /**
         * 预估利润
         */
        MAX_PROFIT(3, "maxProfit", null),
        /**
         * 销量
         */
        SELL_NUM(4, "sellNum", null);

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
