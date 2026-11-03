package com.newzkl.platform.base.biz.market.domain.market.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.model.assembler.market.MarketAssemblerImpl;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 市场销量累加领域测试
 *
 * @author KC
 */
class MarketDomainImplSellNumTest {

    private MarketRepository marketRepository;

    private MarketDomainImpl marketDomain;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        marketRepository = mock(MarketRepository.class);
        ObjectProvider<GoodsSalesProvider> provider = mock(ObjectProvider.class);
        marketDomain = new MarketDomainImpl(marketRepository, new MarketAssemblerImpl(), provider);
    }

    @Test
    @DisplayName("按 SPU 聚合后向每个归属市场扇出")
    void increaseSellNum_shouldFanOutToEveryMarket() {
        when(marketRepository.marketIdsBySpuIds(any())).thenReturn(Map.of(
                1L, List.of(10L, 11L),
                2L, List.of(11L)));

        marketDomain.increaseSellNum(List.of(
                item(1L, 2),
                item(1L, 1),
                item(2L, 4)));

        ArgumentCaptor<UpdateMarketDataReq> captor = ArgumentCaptor.forClass(UpdateMarketDataReq.class);
        verify(marketRepository, times(2)).alterMarketData(captor.capture());
        Map<Long, Integer> deltas = captor.getAllValues().stream()
                .collect(Collectors.toMap(UpdateMarketDataReq::getMarketId, UpdateMarketDataReq::getAlterNum));
        assertEquals(3, deltas.get(10L));
        assertEquals(7, deltas.get(11L));
        assertEquals(MarketEnum.NumType.SELL_NUM, captor.getAllValues().get(0).getType());
    }

    @Test
    @DisplayName("无归属市场时不更新")
    void increaseSellNum_shouldSkipWhenNoMarketRelation() {
        when(marketRepository.marketIdsBySpuIds(any())).thenReturn(Map.of());

        marketDomain.increaseSellNum(List.of(item(1L, 2)));

        verify(marketRepository, never()).alterMarketData(any());
    }

    @Test
    @DisplayName("无效商品行被忽略")
    void increaseSellNum_shouldIgnoreInvalidItems() {
        when(marketRepository.marketIdsBySpuIds(any())).thenReturn(Map.of(1L, List.of(10L)));

        marketDomain.increaseSellNum(List.of(
                item(null, 2),
                item(1L, null),
                item(1L, 0),
                item(1L, -1),
                item(1L, 2)));

        ArgumentCaptor<UpdateMarketDataReq> captor = ArgumentCaptor.forClass(UpdateMarketDataReq.class);
        verify(marketRepository).alterMarketData(captor.capture());
        assertEquals(2, captor.getValue().getAlterNum());
    }

    private SkuOrderMessageVO item(Long spuId, Integer count) {
        SkuOrderMessageVO item = new SkuOrderMessageVO();
        item.setSpuId(spuId);
        item.setCount(count);
        return item;
    }
}
