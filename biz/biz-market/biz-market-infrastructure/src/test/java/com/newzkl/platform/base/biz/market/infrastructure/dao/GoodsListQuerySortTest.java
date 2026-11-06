package com.newzkl.platform.base.biz.market.infrastructure.dao;

import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 商品关系列表查询排序测试
 *
 * <p>锁 XML {@code ${req.sortSQL}} 的入参契约: 编码由查询内部 SortField 枚举解析,
 * 方向走 sortMode, 默认时间倒序</p>
 *
 * @author KC
 */
@DisplayName("商品关系列表查询排序")
class GoodsListQuerySortTest {

    private String sortSql(GoodsListQuery query) {
        return query.getSortSQL();
    }

    @Test
    @DisplayName("未传排序: 默认按关系创建时间倒序")
    void defaultSort_shouldOrderByCreateTimeDesc() {
        assertEquals("order by mgr.create_time DESC", sortSql(new GoodsListQuery()));
    }

    @Test
    @DisplayName("编码 2 价格 + ASC: 解析为 SPU 销售价升序")
    void priceCode_shouldResolveWithExplicitMode() {
        GoodsListQuery query = new GoodsListQuery();
        query.setSortField(List.of("2"));
        query.setSortMode(List.of("ASC"));

        assertEquals("order by sp.sale_price ASC", sortSql(query));
    }

    @Test
    @DisplayName("编码 3 利润: 解析为价差表达式")
    void profitCode_shouldResolveToExpression() {
        GoodsListQuery query = new GoodsListQuery();
        query.setSortField(List.of("3"));
        query.setSortMode(List.of("DESC"));

        assertEquals("order by (sp.unit_price - sp.sale_price) DESC", sortSql(query));
    }

    @Test
    @DisplayName("未知编码: 不拼入排序")
    void unknownCode_shouldNotEmitSortSql() {
        GoodsListQuery query = new GoodsListQuery();
        query.setSortField(List.of("9"));

        assertEquals("", sortSql(query));
    }
}
