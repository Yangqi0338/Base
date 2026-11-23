package com.newzkl.platform.base.biz.market.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.SupplierMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;

import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketRelationDAOSupplierScopeTest {

    private MybatisConfiguration configuration;

    @BeforeEach
    void setUp() {
        configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(MarketRelationExpand.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), MarketRelationDO.class);
        configuration.addMapper(MarketRelationDAO.class);
        InputStream mapperXml = getClass().getClassLoader().getResourceAsStream("mapper/MarketRelationDAO.xml");
        if (mapperXml == null) {
            throw new IllegalStateException("MarketRelationDAO.xml 不存在");
        }
        new XMLMapperBuilder(mapperXml, configuration, "mapper/MarketRelationDAO.xml",
                configuration.getSqlFragments()).parse();
    }

    @Test
    void marketGoodsAreIndependentOfSupplierOwnership() {
        GoodsListQuery query = new GoodsListQuery();
        query.setMarketId(10L);
        String sql = querySql(query);

        assertFalse(sql.contains("sp.account_id"), sql);
        assertFalse(sql.contains("relation_type = 3"), sql);
        assertTrue(sql.contains("mgr.market_id = ?"), sql);
    }

    @Test
    void supplierPageScopesByBindingsAndUsesInclusiveSupplyPriceBounds() throws Exception {
        SupplierMarketGoodsQuery query = new ObjectMapper().readValue("""
                {"sortField":["supplierPrice","sellNum"],"sortMode":["ASC","DESC"]}
                """, SupplierMarketGoodsQuery.class);
        query.setGoodsName("苹果");
        query.setCategoryId(40L);
        query.setSupplierPriceMin(Money.of(100L));
        query.setSupplierPriceMax(Money.of(500L));

        String sql = mappedSql("supplierMarketGoods", java.util.Map.of("query", query, "supplierId", 60L));

        assertTrue(sql.contains("from spu sp where sp.del_flag = 0 and exists ("), sql);
        assertTrue(sql.contains("join market m on m.id = mgr.market_id and m.del_flag = 0"), sql);
        assertTrue(sql.contains("ms.market_id = mgr.market_id and ms.relation_type = 3"), sql);
        assertTrue(sql.contains("mgr.relation_type = 2 and mgr.target_id = sp.id and ms.target_id = ?"), sql);
        assertTrue(sql.contains("sp.`name` like concat('%',?,'%')"), sql);
        assertTrue(sql.contains("sp.category_id = ?"), sql);
        assertTrue(sql.contains("sp.supply_price >= ?"), sql);
        assertTrue(sql.contains("sp.supply_price <= ?"), sql);
        assertTrue(sql.contains("order by sp.supply_price asc,sp.sell_num desc,sp.id desc"), sql);
        assertFalse(sql.contains("sp.account_id"), sql);
    }

    @Test
    void defaultSortIsStableAndCategoryReadsOnlyMaterializedRelations() {
        String goods = mappedSql("supplierMarketGoods", java.util.Map.of(
                "query", new SupplierMarketGoodsQuery(), "supplierId", 60L));
        assertTrue(goods.contains("order by sp.sell_num desc,sp.id desc"), goods);
        String categories = mappedSql("marketGoodsCategories", java.util.Map.of("marketId", 10L, "categoryType", 4));
        assertTrue(categories.contains("mr.market_id = ? and mr.relation_type = ? and mr.target_id = c.id"), categories);
        assertTrue(categories.contains("where c.del_flag = 0 and exists ("), categories);
        assertTrue(categories.contains("join market m on m.id = mr.market_id and m.del_flag = 0"), categories);
        assertFalse(categories.contains("account_id"), categories);
    }

    @Test
    void ignoresUnknownFieldsAndUsesFixedSortDirections() {
        SupplierMarketGoodsQuery query = new SupplierMarketGoodsQuery();
        query.setSortField(List.of("unknownColumn", "2", "sellNum"));
        query.setSortMode(List.of("ASC", "asc", "DESC NULLS FIRST"));
        String sql = mappedSql("supplierMarketGoods", java.util.Map.of("query", query, "supplierId", 60L));

        assertTrue(sql.contains("order by sp.supply_price asc,sp.sell_num desc,sp.id desc"), sql);
        assertFalse(sql.contains("unknown_column"), sql);
        assertFalse(sql.contains("nulls first"), sql);
    }

    @Test
    void defaultsToSalesWhenNoSortFieldIsRecognized() {
        SupplierMarketGoodsQuery query = new SupplierMarketGoodsQuery();
        query.setSortField(List.of("unknownColumn"));
        query.setSortMode(List.of("ASC"));
        String sql = mappedSql("supplierMarketGoods", java.util.Map.of("query", query, "supplierId", 60L));

        assertTrue(sql.contains("order by sp.sell_num desc,sp.id desc"), sql);
    }

    private String querySql(GoodsListQuery query) {
        return mappedSql("queryGoodsRelationList", java.util.Map.of("req", query));
    }

    private String mappedSql(String statement, java.util.Map<String, Object> params) {
        return configuration.getMappedStatement(MarketRelationDAO.class.getName() + "." + statement)
                .getBoundSql(params)
                .getSql()
                .replaceAll("\\s+", " ")
                .replaceAll("\\s*,\\s*", ",")
                .trim()
                .toLowerCase();
    }
}
