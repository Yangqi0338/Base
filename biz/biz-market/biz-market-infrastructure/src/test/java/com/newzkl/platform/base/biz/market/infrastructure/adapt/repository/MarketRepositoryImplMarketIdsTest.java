package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.market.infrastructure.dao.MarketDAO;
import com.newzkl.platform.base.biz.market.infrastructure.dao.MarketRelationDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 市场归属关系查询测试
 *
 * @author KC
 */
class MarketRepositoryImplMarketIdsTest {

    @Test
    @DisplayName("按 SPU 分组并去重市场")
    void marketIdsBySpuIds_shouldGroupAndDistinct() {
        MarketRelationDAO relationDAO = mock(MarketRelationDAO.class);
        MarketDAO marketDAO = mock(MarketDAO.class);
        MarketRepositoryImpl repository = new MarketRepositoryImpl(relationDAO, marketDAO);
        when(relationDAO.getLw(any())).thenReturn(new BaseLambdaQueryWrapper<>(MarketRelationDO.class));
        when(relationDAO.selectList(any())).thenReturn(List.of(
                relation(1L, 10L),
                relation(1L, 10L),
                relation(1L, 11L),
                relation(2L, 11L)));

        Map<Long, List<Long>> result = repository.marketIdsBySpuIds(List.of(1L, 2L));

        assertEquals(new HashSet<>(List.of(10L, 11L)), new HashSet<>(result.getOrDefault(1L, List.of())));
        assertEquals(new HashSet<>(List.of(11L)), new HashSet<>(result.getOrDefault(2L, List.of())));
    }

    private MarketRelationDO relation(Long spuId, Long marketId) {
        MarketRelationDO relation = new MarketRelationDO();
        relation.setTargetId(spuId);
        relation.setMarketId(marketId);
        return relation;
    }
}
