package com.newzkl.platform.base.biz.market.application.service;

import com.newzkl.platform.base.biz.market.application.service.impl.MarketSupplierRelationServiceImpl;
import com.newzkl.platform.base.biz.market.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.req.market.MarketSupplierBindReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.mq.model.port.MarketCatalogNotifyApi;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MarketSupplierRelationServiceTest {

    private static final Long MARKET_ID = 10L;
    private static final Long RETAINED_ID = 20L;
    private static final Long ADDED_ID = 21L;
    private static final Long REMOVED_ID = 22L;

    private final MarketDomain marketDomain = mock(MarketDomain.class);
    private final SupplierApi supplierApi = mock(SupplierApi.class);
    private final MarketCatalogNotifyApi notifyApi = mock(MarketCatalogNotifyApi.class);
    private final MarketSupplierRelationService service =
            new MarketSupplierRelationServiceImpl(marketDomain, supplierApi, notifyApi);

    @BeforeEach
    void setUp() {
        when(marketDomain.queryMarketSuppliers(MARKET_ID)).thenReturn(List.of());
        when(supplierApi.supplier(RETAINED_ID)).thenReturn(supplier(RETAINED_ID, "供应商甲"));
        when(supplierApi.supplier(ADDED_ID)).thenReturn(supplier(ADDED_ID, "供应商乙"));
    }

    @Test
    void bindsMultipleSuppliersOnceWithoutChangingMarketCount() {
        service.bind(request(RETAINED_ID, ADDED_ID, ADDED_ID));

        ArgumentCaptor<MarketChannelRelationDTO> captor = ArgumentCaptor.forClass(MarketChannelRelationDTO.class);
        verify(marketDomain, times(2)).createMarketSupplier(captor.capture());
        assertEquals(List.of(RETAINED_ID, ADDED_ID), captor.getAllValues().stream()
                .map(MarketChannelRelationDTO::getUserId).toList());
        assertEquals(List.of(MARKET_ID, MARKET_ID), captor.getAllValues().stream()
                .map(MarketChannelRelationDTO::getMarketId).toList());
        assertEquals("供应商乙", captor.getValue().getUserName());
        verify(marketDomain, never()).alterMarketData(any());
        verify(notifyApi).suppliersChanged(MARKET_ID, List.of(RETAINED_ID, ADDED_ID), List.of());
    }

    @Test
    void replacesOnlyChangedRelations() {
        when(marketDomain.queryMarketSuppliers(MARKET_ID))
                .thenReturn(List.of(relation(RETAINED_ID), relation(REMOVED_ID)));

        service.bind(request(RETAINED_ID, ADDED_ID));

        verify(marketDomain).removeMarketSuppliers(MARKET_ID, List.of(REMOVED_ID));
        ArgumentCaptor<MarketChannelRelationDTO> captor = ArgumentCaptor.forClass(MarketChannelRelationDTO.class);
        verify(marketDomain).createMarketSupplier(captor.capture());
        assertEquals(ADDED_ID, captor.getValue().getUserId());
        verify(notifyApi).suppliersChanged(MARKET_ID, List.of(ADDED_ID), List.of(REMOVED_ID));
    }

    @Test
    void emptyListClearsAllSupplierRelations() {
        when(marketDomain.queryMarketSuppliers(MARKET_ID))
                .thenReturn(List.of(relation(RETAINED_ID), relation(REMOVED_ID)));

        service.bind(request());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Long>> ids = ArgumentCaptor.forClass(List.class);
        verify(marketDomain).removeMarketSuppliers(eq(MARKET_ID), ids.capture());
        assertEquals(Set.of(RETAINED_ID, REMOVED_ID), Set.copyOf(ids.getValue()));
        verify(marketDomain, never()).createMarketSupplier(any());
        verifyNoInteractions(supplierApi);
        verify(notifyApi).suppliersChanged(MARKET_ID, List.of(), ids.getValue());
    }

    @Test
    void repeatedRequestDoesNotWriteOrPublish() {
        when(marketDomain.queryMarketSuppliers(MARKET_ID)).thenReturn(List.of(relation(RETAINED_ID)));

        service.bind(request(RETAINED_ID, RETAINED_ID));

        verify(marketDomain, never()).createMarketSupplier(any());
        verify(marketDomain, never()).removeMarketSuppliers(any(), any());
        verifyNoInteractions(notifyApi);
    }

    @Test
    void missingSupplierRejectsWholeChange() {
        when(marketDomain.queryMarketSuppliers(MARKET_ID)).thenReturn(List.of(relation(REMOVED_ID)));

        assertThrows(BusinessException.class, () -> service.bind(request(ADDED_ID, 999L)));

        verify(marketDomain, never()).createMarketSupplier(any());
        verify(marketDomain, never()).removeMarketSuppliers(any(), any());
        verifyNoInteractions(notifyApi);
    }

    private MarketSupplierBindReq request(Long... ids) {
        MarketSupplierBindReq req = new MarketSupplierBindReq();
        req.setMarketId(MARKET_ID);
        req.setSupplierIds(List.of(ids));
        return req;
    }

    private MarketChannelRelationDTO relation(Long id) {
        MarketChannelRelationDTO value = new MarketChannelRelationDTO();
        value.setUserId(id);
        return value;
    }

    private SupplierOutVO supplier(Long id, String name) {
        SupplierOutVO value = new SupplierOutVO();
        value.setId(id);
        value.setName(name);
        return value;
    }
}
