package com.newzkl.platform.base.biz.order.application.rpc;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.*;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.facade.model.api.order.*;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

class OrderTagFacadeContractTest {
    @Test
    void detailPreservesPerProductHistoryAndDoesNotFetchCurrentLabels() {
        OrderDomain domain = mock(OrderDomain.class);
        GoodsTagApi tags = mock(GoodsTagApi.class);
        DisplayTagVO delivery = new DisplayTagVO("DELIVERY_TIME", 2);
        OrderSpuInfo first = new OrderSpuInfo();
        first.setId("8");
        first.setTags(List.of(delivery));
        OrderSpuInfo second = new OrderSpuInfo();
        second.setId("9");
        SkuOrderVO sku = new SkuOrderVO();
        sku.setCount(1);
        sku.setSpuId(8L);
        sku.setSpuInfo(first);
        OrderRes order = new OrderRes();
        order.setSpuInfoList(List.of(first, second));
        order.setSkuOrderList(List.of(sku));
        when(domain.orderAggVO(any(com.newzkl.platform.base.biz.order.model.req.query.OrderQuery.class)))
                .thenReturn(order);
        when(tags.historical(anyList(), eq(Identity.MEMBER))).thenReturn(
                List.of(new SpuTagsVO(8L, List.of(delivery)), new SpuTagsVO(9L, List.of())));
        OrderFacadeImpl facade = new OrderFacadeImpl(null, domain, null, null, null, null, null, null, null, null);
        ReflectionTestUtils.setField(facade, "tagViewService", new OrderTagViewService(tags));
        ApiOrderDetailRpcQuery query = ApiOrderDetailRpcQuery.of(42L, "external-order");
        query.setViewerIdentityCode(1000L);
        ApiOrderAggVO response = facade.apiDetail(query);
        assertEquals(List.of(new SpuTagsVO(8L, List.of(delivery)), new SpuTagsVO(9L, List.of())),
                response.getOrder().getSpuTags());
        assertEquals(List.of(delivery), response.getOrderItem().getFirst().getTags());
        verify(domain).orderAggVO(argThat((com.newzkl.platform.base.biz.order.model.req.query.OrderQuery scope) ->
                List.of(42L).equals(scope.getChannelIdList())));
        verify(tags, never()).current(anyList(), any());
        verify(tags, never()).capture(anyList());
    }

    @Test
    void openApiOrderListUsesStoredFactsAndTrustedIdentity() {
        QueryService queryService = mock(QueryService.class);
        OrderDomain domain = mock(OrderDomain.class);
        GoodsTagApi tags = mock(GoodsTagApi.class);
        DisplayTagVO margin = new DisplayTagVO("HIGH_MARGIN", null);
        OrderSpuInfo info = new OrderSpuInfo();
        info.setId("8");
        info.setTags(List.of(margin));
        OrderVO order = new OrderVO();
        order.setSpuInfoList(List.of(info));
        Page<OrderVO> page = new Page<>();
        page.setRecords(List.of(order));
        when(queryService.orderVOList(any())).thenReturn(page);
        when(tags.historical(anyList(), eq(Identity.CHANNEL))).thenReturn(List.of(new SpuTagsVO(8L, List.of(margin))));
        OrderFacadeImpl facade = new OrderFacadeImpl(null, domain, null, queryService, null, null, null, null, null, null);
        ReflectionTestUtils.setField(facade, "tagViewService", new OrderTagViewService(tags));
        ApiOrderListRpcQuery query = ApiOrderListRpcQuery.of(9L, new ApiOrderReq());
        query.setViewerIdentityCode(1002L);
        assertEquals(List.of(new SpuTagsVO(8L,List.of(margin))), facade.apiList(query).getRecords().getFirst().getSpuTags());
        assertEquals(List.of(margin), info.getTags());
        verify(queryService).orderVOList(argThat(scope -> List.of(9L).equals(scope.getChannelIdList())));
    }

    @Test
    void detailIgnoresLegacyNonNumericSpuIds() {
        OrderDomain domain = mock(OrderDomain.class);
        GoodsTagApi tags = mock(GoodsTagApi.class);
        OrderSpuInfo missing = new OrderSpuInfo();
        missing.setTags(List.of(new DisplayTagVO("HIGH_MARGIN", null)));
        OrderSpuInfo invalid = new OrderSpuInfo();
        invalid.setId("legacy");
        invalid.setTags(List.of(new DisplayTagVO("HIGH_MARGIN", null)));
        OrderRes order = new OrderRes();
        order.setSpuInfoList(List.of(missing, invalid));
        when(domain.orderAggVO(any(com.newzkl.platform.base.biz.order.model.req.query.OrderQuery.class)))
                .thenReturn(order);
        OrderFacadeImpl facade = new OrderFacadeImpl(null, domain, null, null, null, null, null, null, null, null);
        ReflectionTestUtils.setField(facade, "tagViewService", new OrderTagViewService(tags));
        ApiOrderDetailRpcQuery query = ApiOrderDetailRpcQuery.of(42L, "external-order");
        query.setViewerIdentityCode(1000L);

        ApiOrderAggVO response = facade.apiDetail(query);

        assertTrue(response.getOrder().getSpuTags().isEmpty());
        verifyNoInteractions(tags);
    }
}
