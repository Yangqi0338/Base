package com.newzkl.platform.base.biz.market.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.market.infrastructure.adapt.repository.MarketRepositoryImpl;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class MarketSupplierUnbindRepositoryTest {

    private final MarketRelationDAO dao = mock(MarketRelationDAO.class);
    private final MarketRepositoryImpl repository = new MarketRepositoryImpl(dao, mock(MarketDAO.class));

    @BeforeEach
    void setUp() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(MarketRelationExpand.class, JacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), MarketRelationDO.class);
    }

    @Test
    void unbindOnlyTouchesSpecifiedMarketAndSupplierRelations() {
        repository.removeMarketSuppliers(10L, List.of(20L, 21L));

        ArgumentCaptor<LambdaQueryWrapper<MarketRelationDO>> condition = ArgumentCaptor.captor();
        verify(dao).delete(condition.capture());
        String sql = condition.getValue().getSqlSegment();
        assertTrue(sql.contains("market_id = "), sql);
        assertTrue(sql.contains("relation_type = "), sql);
        assertTrue(sql.contains("target_id IN "), sql);
        assertEquals(Set.of(10L, 20L, 21L, GoodsRelationEnum.GoodsRelation.MARKET_SUPPLIER),
                Set.copyOf(condition.getValue().getParamNameValuePairs().values()));
    }

    @Test
    void absentScopeCannotExecuteDelete() {
        repository.removeMarketSuppliers(null, List.of(20L));
        repository.removeMarketSuppliers(10L, List.of());

        verifyNoInteractions(dao);
    }
}
