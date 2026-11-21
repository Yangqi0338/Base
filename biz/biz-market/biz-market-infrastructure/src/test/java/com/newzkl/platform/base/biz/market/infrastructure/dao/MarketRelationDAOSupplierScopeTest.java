package com.newzkl.platform.base.biz.market.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;

import java.io.InputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
    void singleMarketQueryJoinsOptionalSupplierAndChecksSpuOwner() {
        GoodsListQuery query = new GoodsListQuery();
        query.setMarketId(10L);

        String sql = querySql(query);

        assertTrue(sql.contains("left join market_relation ms on ms.market_id = mgr.market_id and ms.relation_type = 3"), sql);
        assertTrue(sql.contains("(ms.target_id is null or sp.account_id = ms.target_id)"), sql);
        assertTrue(sql.contains("mgr.market_id = ?"), sql);
    }

    @Test
    void marketWithoutSupplierUsesNullRelationToKeepOriginalResults() {
        GoodsListQuery query = new GoodsListQuery();
        query.setMarketId(10L);
        query.setGoodsName("苹果");

        String sql = querySql(query);

        assertTrue(sql.contains("(ms.target_id is null or sp.account_id = ms.target_id)"), sql);
        assertTrue(sql.contains("sp.`name` like concat('%',?,'%')"), sql);
    }

    @Test
    void crossMarketQueryUsesEachGoodsRelationMarketForSupplierRule() {
        String sql = querySql(new GoodsListQuery());

        assertTrue(sql.contains("left join market_relation ms on ms.market_id = mgr.market_id and ms.relation_type = 3"), sql);
        assertTrue(sql.contains("(ms.target_id is null or sp.account_id = ms.target_id)"), sql);
    }

    private String querySql(GoodsListQuery query) {
        return configuration.getMappedStatement(MarketRelationDAO.class.getName() + ".queryGoodsRelationList")
                .getBoundSql(java.util.Map.of("req", query))
                .getSql()
                .replaceAll("\\s+", " ")
                .trim()
                .toLowerCase();
    }
}
