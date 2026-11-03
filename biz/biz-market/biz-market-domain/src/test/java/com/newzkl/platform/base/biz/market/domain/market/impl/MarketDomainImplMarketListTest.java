package com.newzkl.platform.base.biz.market.domain.market.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.model.assembler.market.MarketAssemblerImpl;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.query.market.MarketQuery;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.GoodsSalesSummary;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 市场列表销量读取测试
 *
 * @author KC
 */
class MarketDomainImplMarketListTest {

    private MarketRepository marketRepository;

    private GoodsSalesProvider goodsSalesProvider;

    private MarketDomainImpl marketDomain;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        marketRepository = mock(MarketRepository.class);
        goodsSalesProvider = mock(GoodsSalesProvider.class);
        ObjectProvider<GoodsSalesProvider> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(goodsSalesProvider);
        marketDomain = new MarketDomainImpl(marketRepository, new MarketAssemblerImpl(), provider);
    }

    @Test
    @DisplayName("市场列表 sellNum 读本地存储值, sellAmount 仍取 BI")
    void queryMarketList_shouldKeepStoredSellNum() {
        MarketDTO market = new MarketDTO();
        market.setId(10L);
        market.setSellNum(10);
        market.setSellAmount(Money.of(1));
        Page<MarketDTO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(market));
        when(marketRepository.queryMarketList(any())).thenReturn(page);

        GoodsSalesSummary summary = new GoodsSalesSummary();
        summary.setSalesCount(99);
        summary.setSalesAmount(Money.of(2));
        when(goodsSalesProvider.queryMarketGoodsSales(any())).thenReturn(Map.of(10L, summary));

        MarketRes result = marketDomain.queryMarketList(new MarketQuery()).getRecords().get(0);

        assertEquals(10, result.getSellNum());
        assertEquals(2L, result.getSellAmount().getCent());
    }
}
