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
        query.setSupplyPrice(new Money[]{Money.of(100L), Money.of(500L)});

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
    void categoryQueryScopesAndDeduplicatesAcrossSupplierMarkets() {
        String categories = mappedSql("marketGoodsCategories", java.util.Map.of(
                "supplierId", 60L, "categoryType", 4));

        assertTrue(categories.contains("select distinct category.target_id"), categories);
        assertTrue(categories.contains("category.relation_type = ?"), categories);
        assertTrue(categories.contains("supplier.market_id = category.market_id and supplier.relation_type = 3"), categories);
        assertTrue(categories.contains("supplier.target_id = ?"), categories);
        assertFalse(categories.contains("spu_category"), categories);
        assertFalse(categories.contains("marketid"), categories);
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

    @Test
    void boundMarketReviewConditionIsAbsentOnLocalDeployments() {
        var query = new com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsQuery();
        var params = java.util.Map.<String, Object>of("query", query);
        assertFalse(mappedSql("queryMarketGoods", params).contains("platform_audit_flag"));
        query.setRequirePlatformAudit(true);
        assertTrue(mappedSql("queryMarketGoods", params).contains("sp.platform_audit_flag = 1"));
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
