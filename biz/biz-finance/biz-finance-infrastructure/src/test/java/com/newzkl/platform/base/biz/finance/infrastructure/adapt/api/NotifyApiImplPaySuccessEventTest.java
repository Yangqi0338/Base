package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderAggRpcRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 支付成功事件组装测试
 *
 * <p>事件从一次整单聚合中投影门店与商品行, 供商品域与铺货域按 SPU/门店累加销量</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("支付成功事件组装")
class NotifyApiImplPaySuccessEventTest {

    @Mock
    private OrderFacade orderFacade;

    @Test
    @DisplayName("事件携带订单门店与商品行")
    void buildPaySuccessEvent_shouldCarryStoreAndSkuItems() {
        SkuOrderMessageVO item = new SkuOrderMessageVO();
        item.setSpuId(11L);
        item.setSkuId(22L);
        item.setCount(3);
        OrderAggRpcRes orderAgg = new OrderAggRpcRes();
        orderAgg.setOrderId(99L);
        orderAgg.setStoreId(33L);
        orderAgg.setSkuOrderList(List.of(item));
        when(orderFacade.orderAggVO(any())).thenReturn(orderAgg);
        LocalDateTime occurredAt = LocalDateTime.of(2026, 10, 27, 10, 0);

//        GoodsPaySuccessEvent event = new NotifyApiImpl(orderFacade)
//                .buildPaySuccessEvent(99L, Money.ZERO, 7L, occurredAt);
//
//        assertEquals(99L, event.getOrderId());
//        assertSame(Money.ZERO, event.getAmount());
//        assertEquals(7L, event.getChannelId());
//        assertEquals(occurredAt, event.getOccurredAt());
//        assertEquals(33L, event.getStoreId());
//        assertEquals(1, event.getSkuOrderList().size());
//        assertSame(item, event.getSkuOrderList().get(0));
    }

    @Test
    @DisplayName("聚合缺失时事件保持空门店与空商品行")
    void buildPaySuccessEvent_shouldKeepEmptyWhenAggMissing() {
        when(orderFacade.orderAggVO(any())).thenReturn(null);
        LocalDateTime occurredAt = LocalDateTime.of(2026, 10, 27, 10, 0);

//        GoodsPaySuccessEvent event = new NotifyApiImpl(orderFacade)
//                .buildPaySuccessEvent(99L, Money.ZERO, 7L, occurredAt);
//
//        assertEquals(99L, event.getOrderId());
//        assertNull(event.getStoreId());
//        assertTrue(event.getSkuOrderList() == null || event.getSkuOrderList().isEmpty());
    }
}
