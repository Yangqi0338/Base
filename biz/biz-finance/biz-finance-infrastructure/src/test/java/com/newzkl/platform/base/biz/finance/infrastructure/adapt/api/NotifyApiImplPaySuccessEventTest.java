package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.facade.OrderFacade;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 支付成功事件组装测试
 *
 * <p>事件必须携带订单商品行, 供商品域与铺货域按 SPU/门店累加销量</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("支付成功事件组装")
class NotifyApiImplPaySuccessEventTest {

    @Mock
    private OrderFacade orderFacade;

    @Test
    @DisplayName("事件携带订单归属门店")
    void buildPaySuccessEvent_shouldCarryStoreId() {
        when(orderFacade.getOrderStoreId(any())).thenReturn(Map.of(99L, 33L));
        LocalDateTime occurredAt = LocalDateTime.of(2026, 10, 27, 10, 0);

        GoodsPaySuccessEvent event = new NotifyApiImpl(orderFacade)
                .buildPaySuccessEvent(99L, Money.ZERO, 7L, occurredAt);

        assertEquals(33L, event.getStoreId());
    }

    @Test
    @DisplayName("事件携带订单商品行")
    void buildPaySuccessEvent_shouldCarrySkuOrderList() {
        SkuOrderMessageVO item = new SkuOrderMessageVO();
        item.setSpuId(11L);
        item.setSkuId(22L);
        item.setCount(3);
        item.setStoreId(33L);
        when(orderFacade.listSkuOrderMessages(any())).thenReturn(List.of(item));
        LocalDateTime occurredAt = LocalDateTime.of(2026, 10, 27, 10, 0);

        GoodsPaySuccessEvent event = new NotifyApiImpl(orderFacade)
                .buildPaySuccessEvent(99L, Money.ZERO, 7L, occurredAt);

        assertEquals(99L, event.getOrderId());
        assertSame(Money.ZERO, event.getAmount());
        assertEquals(7L, event.getChannelId());
        assertEquals(occurredAt, event.getOccurredAt());
        assertEquals(1, event.getSkuOrderList().size());
        assertSame(item, event.getSkuOrderList().get(0));
    }
}
