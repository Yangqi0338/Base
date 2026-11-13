package com.newzkl.platform.base.biz.order.domain.service;

import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class OrderTagSnapshotTest {
    private final GoodsTagApi api = mock(GoodsTagApi.class);
    private final OrderTagDomain domain = new OrderTagDomain(api);

    @Test
    void capturesCompleteFactsForAllCopiesAndRefreshesPreview() {
        OrderRes order = order();
        DisplayTagVO tag = new DisplayTagVO("HIGH_MARGIN", null);
        when(api.capture(List.of(1L))).thenReturn(List.of(new SpuTagsVO(1L, List.of(tag))));
        domain.capture(order);
        assertEquals(List.of(tag), order.getSpuInfoList().getFirst().getTags());
        assertEquals(List.of(tag), order.getSkuOrderList().getFirst().getSpuInfo().getTags());
        when(api.capture(List.of(1L))).thenReturn(List.of(new SpuTagsVO(1L, List.of())));
        domain.capture(order);
        assertTrue(order.getSpuInfoList().getFirst().getTags().isEmpty());
    }

    @Test
    void deliveryDaysAreStoredWithTheTagItself() {
        OrderRes order = order();
        DisplayTagVO delivery = new DisplayTagVO("DELIVERY_TIME", 2);
        when(api.capture(List.of(1L))).thenReturn(List.of(new SpuTagsVO(1L, List.of(delivery))));
        domain.capture(order);
        assertEquals(List.of(delivery), order.getSpuInfoList().getFirst().getTags());
    }

    @Test
    void captureFailureLeavesEmptyTags() {
        when(api.capture(List.of(1L))).thenThrow(new IllegalStateException("test read unavailable"));
        OrderRes order = order();
        domain.capture(order);
        assertTrue(order.getSpuInfoList().getFirst().getTags().isEmpty());
    }

    @Test
    void captureIgnoresMissingOrNonNumericSpuId() {
        OrderSpuInfo missing = new OrderSpuInfo();
        OrderSpuInfo invalid = new OrderSpuInfo();
        invalid.setId("legacy");
        SkuOrderVO sku = new SkuOrderVO();
        sku.setSpuInfo(missing);
        OrderRes order = new OrderRes();
        order.setSpuInfoList(List.of(missing, invalid));
        order.setSkuOrderList(List.of(sku));

        domain.capture(order);

        assertTrue(missing.getTags().isEmpty());
        assertTrue(invalid.getTags().isEmpty());
        verifyNoInteractions(api);
    }

    private OrderRes order() {
        OrderSpuInfo first = new OrderSpuInfo();
        first.setId("1");
        OrderSpuInfo second = new OrderSpuInfo();
        second.setId("1");
        SkuOrderVO sku = new SkuOrderVO();
        sku.setSpuId(1L);
        sku.setSpuInfo(second);
        OrderRes order = new OrderRes();
        order.setSpuInfoList(List.of(first));
        order.setSkuOrderList(List.of(sku));
        return order;
    }
}
