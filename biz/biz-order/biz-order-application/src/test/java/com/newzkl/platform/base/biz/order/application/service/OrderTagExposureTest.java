package com.newzkl.platform.base.biz.order.application.service;

import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

class OrderTagExposureTest {
    @Test
    void missingCachedCreateResultKeepsOriginalEmptyResult() {
        OrderTagViewService service = new OrderTagViewService(mock(GoodsTagApi.class));
        assertNull(service.view((com.newzkl.platform.base.biz.order.model.res.OrderCreateRes) null));
    }

    @Test
    void legacySnapshotHasNoCurrentLookupAndDoesNotBackfill() throws Exception {
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        OrderSpuInfo old = mapper.readValue("{\"id\":\"8\",\"name\":\"旧商品\"}", OrderSpuInfo.class);
        assertTrue(old.getTags().isEmpty());
        GoodsTagApi api = mock(GoodsTagApi.class);
        when(api.historical(anyList(), any())).thenReturn(List.of(new SpuTagsVO(8L, List.of())));
        OrderRes order = new OrderRes();
        order.setSpuInfoList(List.of(old));
        OrderRes response = new OrderTagViewService(api).view(order, Identity.MEMBER);
        assertTrue(response.getSpuInfoList().getFirst().getTags().isEmpty());
        verify(api, never()).current(anyList(), any());
        verify(api, never()).capture(anyList());
    }

    @Test
    void legacyMissingOrInvalidSpuIdDoesNotBreakProjection() {
        GoodsTagApi api = mock(GoodsTagApi.class);
        OrderSpuInfo missing = new OrderSpuInfo();
        missing.setTags(List.of(new DisplayTagVO("HIGH_MARGIN", null)));
        OrderSpuInfo invalid = new OrderSpuInfo();
        invalid.setId("legacy");
        invalid.setTags(List.of(new DisplayTagVO("HIGH_MARGIN", null)));
        OrderRes order = new OrderRes();
        order.setSpuInfoList(List.of(missing, invalid));

        OrderRes response = new OrderTagViewService(api).view(order, Identity.MEMBER);

        assertEquals(2, response.getSpuInfoList().size());
        assertTrue(response.getSpuInfoList().stream().allMatch(info -> info.getTags().isEmpty()));
        verifyNoInteractions(api);
    }

    @Test
    void memberJsonHasNoSensitiveCopyAndOriginalFactsRemainAvailable() throws Exception {
        GoodsTagApi api = mock(GoodsTagApi.class);
        DisplayTagVO margin = new DisplayTagVO("HIGH_MARGIN", null);
        OrderSpuInfo info = new OrderSpuInfo();
        info.setId("1");
        info.setTags(List.of(margin));
        SkuOrderVO sku = new SkuOrderVO();
        sku.setSpuId(1L);
        sku.setCount(1);
        sku.setSpuInfo(info);
        OrderRes order = new OrderRes();
        order.setSpuInfoList(List.of(info));
        order.setSkuOrderList(List.of(sku));
        when(api.historical(anyList(), eq(Identity.MEMBER))).thenReturn(List.of(new SpuTagsVO(1L,List.of())));
        when(api.historical(anyList(), eq(Identity.CHANNEL))).thenReturn(List.of(new SpuTagsVO(1L,List.of(margin))));
        OrderTagViewService service = new OrderTagViewService(api);
        OrderRes member = service.view(order, Identity.MEMBER);
        assertFalse(new ObjectMapper().writeValueAsString(member).contains("HIGH_MARGIN"));
        assertEquals(List.of(margin), order.getSpuInfoList().getFirst().getTags());
        assertEquals(List.of(margin), service.view(order, Identity.CHANNEL).getSkuOrderList().getFirst().getSpuInfo().getTags());
        assertNotSame(order, member);
        assertNotSame(info, member.getSpuInfoList().getFirst());
        com.newzkl.platform.base.biz.order.model.res.OrderCreateRes cached =
                new com.newzkl.platform.base.biz.order.model.res.OrderCreateRes();
        cached.setOrderAgg(order);
        try (org.mockito.MockedStatic<com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils> security =
                mockStatic(com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils.class)) {
            security.when(com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils::getIdentity)
                    .thenReturn(Identity.CHANNEL);
            security.when(com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils::getClientOrNull)
                    .thenReturn(com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Client.USER);
            String response = new ObjectMapper().writeValueAsString(service.view(cached));
            assertFalse(response.contains("HIGH_MARGIN"));
            assertSame(order, cached.getOrderAgg());
            assertEquals(List.of(margin), info.getTags());
        }
    }
}
