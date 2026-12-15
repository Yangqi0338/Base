package com.newzkl.platform.base.biz.market.application.service;

import com.newzkl.platform.base.biz.market.application.MarketRelationProvider;
import com.newzkl.platform.base.biz.market.application.service.impl.MarketRelationServiceImpl;
import com.newzkl.platform.base.biz.market.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.facade.model.MarketChannelBindRpcReq;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MarketRelationServiceImplTest {

    private static final Long CHANNEL_ID = 100L;
    private static final Long SUPPLIER_ID = 20L;

    private MarketDomain marketDomain;
    private MarketRelationService service;

    @BeforeEach
    void setUp() {
        marketDomain = mock(MarketDomain.class);
        service = new MarketRelationServiceImpl(mock(ChannelApi.class), mock(SupplierApi.class), marketDomain);
    }

    @Test
    void supplierMultipleMarketsAreAllBoundToChannel() {
        when(marketDomain.querySupplierMarkets(SUPPLIER_ID)).thenReturn(List.of(relation(10L), relation(11L)));

        service.bindChannelToSupplierMarkets(CHANNEL_ID, SUPPLIER_ID);

        ArgumentCaptor<ClientBindMarketReq> captor = ArgumentCaptor.forClass(ClientBindMarketReq.class);
        verify(marketDomain, org.mockito.Mockito.times(2)).appChannelBindMarket(captor.capture());
        assertEquals(List.of(10L, 11L), captor.getAllValues().stream().map(ClientBindMarketReq::getMarketId).toList());
        assertEquals(List.of(CHANNEL_ID, CHANNEL_ID), captor.getAllValues().stream().map(ClientBindMarketReq::getUserId).toList());
    }

    @Test
    void supplierWithoutMarketDoesNotBindChannel() {
        when(marketDomain.querySupplierMarkets(SUPPLIER_ID)).thenReturn(List.of());

        service.bindChannelToSupplierMarkets(CHANNEL_ID, SUPPLIER_ID);

        verify(marketDomain, never()).appChannelBindMarket(any());
    }

    @Test
    void exclusiveCreationUsesSystemPathOnly() {
        MarketDTO market = new MarketDTO();
        when(marketDomain.createExclusiveMarket(market, CHANNEL_ID)).thenReturn(10L);

        assertEquals(10L, service.createExclusiveMarket(market, CHANNEL_ID));

        verify(marketDomain, never()).saveMarket(any());
        verify(marketDomain, never()).appChannelBindMarket(any());
    }

    @Test
    void facadeDelegatesChannelAndSupplierToMarketInitialization() {
        MarketRelationService relationService = mock(MarketRelationService.class);
        MarketRelationProvider provider = new MarketRelationProvider(relationService);
        MarketChannelBindRpcReq req = new MarketChannelBindRpcReq();
        req.setChannelId(CHANNEL_ID);
        req.setSupplierId(SUPPLIER_ID);

        provider.bindChannelToSupplierMarkets(req);

        verify(relationService).bindChannelToSupplierMarkets(CHANNEL_ID, SUPPLIER_ID);
    }

    private MarketChannelRelationDTO relation(Long marketId) {
        MarketChannelRelationDTO relation = new MarketChannelRelationDTO();
        relation.setMarketId(marketId);
        relation.setUserId(SUPPLIER_ID);
        return relation;
    }
}
