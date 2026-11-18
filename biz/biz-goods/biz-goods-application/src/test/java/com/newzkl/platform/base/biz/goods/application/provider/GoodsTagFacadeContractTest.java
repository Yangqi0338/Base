package com.newzkl.platform.base.biz.goods.application.provider;

import com.newzkl.platform.base.biz.goods.domain.tag.*;
import com.newzkl.platform.base.biz.goods.facade.model.*;
import com.newzkl.platform.base.biz.goods.model.tag.*;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class GoodsTagFacadeContractTest {
    private final SpuTagDomain domain = mock(SpuTagDomain.class);
    private final DeliveryTimeTagDomain deliveryDomain = mock(DeliveryTimeTagDomain.class);
    private final ShortVideoTagDomain shortVideoDomain = mock(ShortVideoTagDomain.class);
    private final FreeShippingTagDomain freeShippingDomain = mock(FreeShippingTagDomain.class);
    private final HighMarginTagDomain highMarginDomain = mock(HighMarginTagDomain.class);
    private final NewProductTagDomain newProductDomain = mock(NewProductTagDomain.class);
    private final GoodsTagProvider provider = new GoodsTagProvider(
            domain, deliveryDomain, shortVideoDomain, freeShippingDomain, highMarginDomain,
            newProductDomain, new SpuTagPolicy());

    @Test
    void groupsDeduplicatedProductsAndFiltersAtThePublicReadBoundary() {
        when(domain.list(List.of(1L))).thenReturn(List.of());
        when(deliveryDomain.derive(any())).thenReturn(List.of());
        when(shortVideoDomain.derive(any())).thenReturn(List.of());
        when(freeShippingDomain.derive(any())).thenReturn(List.of());
        when(highMarginDomain.derive(List.of(1L))).thenReturn(List.of(tag(1L, SpuTagDefinition.HIGH_MARGIN)));
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(List.of(1L, 1L));
        query.setIdentityCode(1000L);
        assertEquals(List.of(new SpuTagsVO(1L, List.of())), provider.current(query));
        query.setIdentityCode(1002L);
        assertEquals(List.of(new DisplayTagVO("HIGH_MARGIN", null)),
                provider.current(query).getFirst().tags());
        GoodsTagCaptureRpcQuery capture = new GoodsTagCaptureRpcQuery();
        capture.setSpuIds(List.of(1L));
        assertEquals(List.of(new DisplayTagVO("HIGH_MARGIN", null)),
                provider.capture(capture).getFirst().tags());
    }

    @Test
    void deliveryDaysAreDerivedAndHistoryUsesStoredSnapshot() {
        SpuTagDTO delivery = tag(1L, SpuTagDefinition.DELIVERY_TIME);
        delivery.setDeliveryDays(3);
        when(domain.list(List.of(1L))).thenReturn(List.of());
        when(deliveryDomain.derive(List.of(1L))).thenReturn(List.of(delivery));
        when(shortVideoDomain.derive(any())).thenReturn(List.of());
        when(freeShippingDomain.derive(any())).thenReturn(List.of());
        GoodsTagsRpcQuery current = new GoodsTagsRpcQuery();
        current.setSpuIds(List.of(1L));
        current.setIdentityCode(1000L);
        assertEquals(List.of(new DisplayTagVO("DELIVERY_TIME", 3)),
                provider.current(current).getFirst().tags());
        GoodsTagHistoryRpcQuery history = new GoodsTagHistoryRpcQuery();
        history.setSnapshots(List.of(new SpuTagsVO(1L, List.of(new DisplayTagVO("DELIVERY_TIME", 3)))));
        history.setIdentityCode(1000L);
        assertEquals(List.of(new DisplayTagVO("DELIVERY_TIME", 3)),
                provider.historical(history).getFirst().tags());
    }

    @Test
    void shortVideoIsDerivedAndPrecomputedHitsReuseTheCallerResult() {
        when(domain.list(List.of(1L))).thenReturn(List.of());
        when(deliveryDomain.derive(any())).thenReturn(List.of());
        when(shortVideoDomain.derive(List.of(1L))).thenReturn(List.of(tag(1L, SpuTagDefinition.SHORT_VIDEO)));
        when(freeShippingDomain.derive(any())).thenReturn(List.of());
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(List.of(1L));
        query.setIdentityCode(1000L);
        assertEquals(List.of(new DisplayTagVO("SHORT_VIDEO", null)),
                provider.current(query).getFirst().tags());
        assertEquals(List.of(new DisplayTagVO("SHORT_VIDEO", null)),
                provider.current(query, Set.of(1L)).getFirst().tags());
        assertTrue(provider.current(query, Set.of()).getFirst().tags().isEmpty());
        verify(shortVideoDomain, times(1)).derive(List.of(1L));
    }

    @Test
    void shortVideoFailureOnlyDropsShortVideo() {
        when(domain.list(List.of(1L))).thenReturn(List.of(tag(1L, SpuTagDefinition.HOT_SALE)));
        when(deliveryDomain.derive(any())).thenReturn(List.of());
        when(shortVideoDomain.derive(any())).thenThrow(new IllegalStateException("video unavailable"));
        when(freeShippingDomain.derive(any())).thenReturn(List.of());
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(List.of(1L));
        query.setIdentityCode(1000L);
        assertEquals(List.of(new DisplayTagVO("HOT_SALE", null)),
                provider.current(query).getFirst().tags());
    }

    @Test
    void persistedDerivedRowsAreIgnored() {
        SpuTagDTO stale = tag(1L, SpuTagDefinition.DELIVERY_TIME);
        stale.setDeliveryDays(9);
        SpuTagDTO derived = tag(1L, SpuTagDefinition.DELIVERY_TIME);
        derived.setDeliveryDays(5);
        when(domain.list(List.of(1L))).thenReturn(List.of(stale));
        when(deliveryDomain.derive(List.of(1L))).thenReturn(List.of(derived));
        when(shortVideoDomain.derive(any())).thenReturn(List.of());
        when(freeShippingDomain.derive(any())).thenReturn(List.of());
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(List.of(1L));
        query.setIdentityCode(1000L);
        assertEquals(List.of(new DisplayTagVO("DELIVERY_TIME", 5)),
                provider.current(query).getFirst().tags());
    }

    @Test
    void persistedHighMarginRowsAreIgnoredBecauseTheCodeIsDerived() {
        SpuTagDTO stale = tag(1L, SpuTagDefinition.HIGH_MARGIN);
        when(domain.list(List.of(1L))).thenReturn(List.of(stale));
        when(deliveryDomain.derive(any())).thenReturn(List.of());
        when(shortVideoDomain.derive(any())).thenReturn(List.of());
        when(freeShippingDomain.derive(any())).thenReturn(List.of());
        when(highMarginDomain.derive(List.of(1L))).thenReturn(List.of());
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(List.of(1L));
        query.setIdentityCode(1002L);
        assertTrue(provider.current(query).getFirst().tags().isEmpty());
    }

    @Test
    void externalJsonOnlyContainsCodeAndDeliveryDays() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        assertEquals("{\"code\":\"NEW_PRODUCT\"}",
                mapper.writeValueAsString(new DisplayTagVO("NEW_PRODUCT", null)));
        assertEquals("{\"code\":\"DELIVERY_TIME\",\"deliveryDays\":3}",
                mapper.writeValueAsString(new DisplayTagVO("DELIVERY_TIME", 3)));
    }

    @Test
    void unknownIdentityAndEmptyRequestsNeverExpandAccess() {
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(List.of());
        assertTrue(provider.current(query).isEmpty());
        GoodsTagHistoryRpcQuery history = new GoodsTagHistoryRpcQuery();
        history.setSnapshots(List.of());
        assertTrue(provider.historical(history).isEmpty());
    }

    @Test
    void freeShippingIsDerivedForEveryIdentifiedViewer() {
        when(domain.list(List.of(1L))).thenReturn(List.of());
        when(deliveryDomain.derive(any())).thenReturn(List.of());
        when(shortVideoDomain.derive(any())).thenReturn(List.of());
        when(freeShippingDomain.derive(List.of(1L))).thenReturn(List.of(tag(1L, SpuTagDefinition.FREE_SHIPPING)));
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(List.of(1L));
        query.setIdentityCode(1000L);
        assertEquals(List.of(new DisplayTagVO("FREE_SHIPPING", null)),
                provider.current(query).getFirst().tags());
        GoodsTagCaptureRpcQuery capture = new GoodsTagCaptureRpcQuery();
        capture.setSpuIds(List.of(1L));
        assertEquals(List.of(new DisplayTagVO("FREE_SHIPPING", null)),
                provider.capture(capture).getFirst().tags());
    }

    @Test
    void freeShippingFailureOnlyDropsFreeShipping() {
        when(domain.list(List.of(1L))).thenReturn(List.of(tag(1L, SpuTagDefinition.HOT_SALE)));
        when(deliveryDomain.derive(any())).thenReturn(List.of());
        when(shortVideoDomain.derive(any())).thenReturn(List.of());
        when(freeShippingDomain.derive(any())).thenThrow(new IllegalStateException("freight unavailable"));
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(List.of(1L));
        query.setIdentityCode(1000L);
        assertEquals(List.of(new DisplayTagVO("HOT_SALE", null)),
                provider.current(query).getFirst().tags());
    }

    @Test
    void newProductIsDerivedForCurrentViewAndCapture() {
        when(domain.list(List.of(1L))).thenReturn(List.of());
        when(deliveryDomain.derive(any())).thenReturn(List.of());
        when(shortVideoDomain.derive(any())).thenReturn(List.of());
        when(freeShippingDomain.derive(any())).thenReturn(List.of());
        when(newProductDomain.derive(List.of(1L))).thenReturn(List.of(tag(1L, SpuTagDefinition.NEW_PRODUCT)));
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(List.of(1L));
        query.setIdentityCode(1000L);
        assertEquals(List.of(new DisplayTagVO("NEW_PRODUCT", null)),
                provider.current(query).getFirst().tags());
        GoodsTagCaptureRpcQuery capture = new GoodsTagCaptureRpcQuery();
        capture.setSpuIds(List.of(1L));
        assertEquals(List.of(new DisplayTagVO("NEW_PRODUCT", null)),
                provider.capture(capture).getFirst().tags());
    }

    @Test
    void maintainMapsItemsAndPersistedReturnsStoredCodes() {
        GoodsTagMaintainItem hit = new GoodsTagMaintainItem();
        hit.setSpuId(1L);
        hit.setTagCode("HOT_SALE");
        hit.setHit(true);
        hit.setEffectiveTime(LocalDateTime.of(2026, 11, 18, 0, 0));
        hit.setExpireTime(LocalDateTime.of(2026, 11, 20, 0, 0));
        GoodsTagMaintainItem stale = new GoodsTagMaintainItem();
        stale.setSpuId(3L);
        stale.setTagCode("HOT_SALE");
        stale.setHit(false);
        GoodsTagMaintainRpcCommand command = new GoodsTagMaintainRpcCommand();
        command.setItems(List.of(hit, stale));

        provider.maintain(command);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<SpuTagDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(domain).maintainBatch(captor.capture());
        assertEquals(SpuTagDefinition.HOT_SALE, captor.getValue().getFirst().getTagCode());
        assertEquals(1L, captor.getValue().getFirst().getSpuId());
        assertEquals(LocalDateTime.of(2026, 11, 20, 0, 0), captor.getValue().getFirst().getExpireTime());
        verify(domain).removeBatch(SpuTagDefinition.HOT_SALE, List.of(3L));

        when(domain.listByCodes(List.of(SpuTagDefinition.HIGH_MARGIN)))
                .thenReturn(List.of(tag(2L, SpuTagDefinition.HIGH_MARGIN)));
        GoodsTagPersistedRpcQuery query = new GoodsTagPersistedRpcQuery();
        query.setTagCodes(List.of("HIGH_MARGIN"));
        assertEquals(List.of(new SpuTagCodeVO(2L, "HIGH_MARGIN")), provider.persisted(query));
    }

    @Test
    void maintainRejectsUnknownCode() {
        GoodsTagMaintainItem item = new GoodsTagMaintainItem();
        item.setSpuId(1L);
        item.setTagCode("UNKNOWN");
        item.setHit(true);
        GoodsTagMaintainRpcCommand command = new GoodsTagMaintainRpcCommand();
        command.setItems(List.of(item));

        assertThrows(BusinessException.class, () -> provider.maintain(command));
        verifyNoInteractions(domain);
    }

    private SpuTagDTO tag(Long spuId, SpuTagDefinition definition) {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setSpuId(spuId);
        tag.setTagCode(definition);
        return tag;
    }
}
