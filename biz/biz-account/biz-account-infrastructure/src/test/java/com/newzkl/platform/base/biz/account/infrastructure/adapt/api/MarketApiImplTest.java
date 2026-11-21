package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.market.facade.MarketRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.MarketChannelBindRpcReq;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MarketApiImplTest {

    @Test
    void channelAndSupplierArePassedToMarketFacade() {
        MarketApiImpl api = new MarketApiImpl();
        MarketRelationFacade facade = mock(MarketRelationFacade.class);
        ReflectionTestUtils.setField(api, "marketRelationFacade", facade);

        api.bindSupplierMarkets(100L, 20L);

        ArgumentCaptor<MarketChannelBindRpcReq> captor = ArgumentCaptor.forClass(MarketChannelBindRpcReq.class);
        verify(facade).bindSupplierMarkets(captor.capture());
        assertEquals(100L, captor.getValue().getChannelId());
        assertEquals(20L, captor.getValue().getSupplierId());
    }
}
