package com.newzkl.platform.base.biz.market.model.query.relation;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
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
public class GoodsListQuery extends PageQuery {

    /**
     * 商品id
     */
    private Long goodsId;

    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 市场id
     */
    private Long marketId;
    /**
     * 分类ID
     */
    private Long categoryId;
    /**
     * 用户id
     */
    private Long userId;
    /**
     * 商品ID集合
     */
    private List<Long> goodsIdList;

    /**
     * 关系类型
     */
    private GoodsRelationEnum.GoodsRelation relationType;

    /** 绑定身份类型 */
    private AccountEnum.Identity bindType;
    /**
     * 商品上下架状态
     *
     * @ext 2 上架 3 下架
     */
    private String spuState;
    /**
     * 销售价左
     */
    private Integer salePriceL;

    /**
     * 销售价右
     */
    private Integer salePriceR;

    /**
     * 商品关系列表排序方案
     *
     * <p>列名带表别名, 与 {@code MarketRelationDAO.xml} 的 join 结果集一致;
     * 利润用价差表达式, 不依赖 select 别名</p>
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序, 按关系创建时间倒序
         */
        DEFAULT(-1, "mgr.create_time", "DESC"),
        /**
         * 关系创建时间
         */
        CREATE_TIME(1, "mgr.create_time", null),
        /**
         * SPU 销售价
         */
        SALE_PRICE(2, "sp.sale_price", null),
        /**
         * 利润, 零售价减销售价
         */
        PROFIT(3, "(sp.unit_price - sp.sale_price)", null);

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
