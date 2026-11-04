package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.biz.order.model.support.api.order.RefundPassEvent;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("供应商工作台生产端事件负载")
class SupplierWorkbenchEventPayloadTest {

    @Test
    @DisplayName("支付明细携带品牌快照")
    void orderGoodsSoldItemShouldCarryBrand() {
        OrderGoodsSoldItem item = new OrderGoodsSoldItem();
        item.setSpuId(1L);
        item.setBrandId(2L);
        assertEquals(2L, item.getBrandId());
    }

    @Test
    @DisplayName("退款明细携带订单主键与货款退款额")
    void refundEventShouldCarryOrderAndItemAmount() {
        RefundPassEvent event = new RefundPassEvent();
        event.setOrderId(100L);
        RefundPassEvent.Item item = new RefundPassEvent.Item();
        item.setSpuId(1L);
        item.setSupplierAmount(Money.of(500L));
        event.setItem(List.of(item));
        assertEquals(100L, event.getOrderId());
        assertEquals(Money.of(500L), event.getItem().getFirst().getSupplierAmount());
    }

    @Test
    @DisplayName("结算事件携带保证金抽成")
    void settleEventShouldCarryDepositAmount() {
        SettleDoneEvent event = new SettleDoneEvent(300L, 11L, Money.of(1000L), Money.of(200L),
                LocalDateTime.of(2025, 3, 1, 10, 0));
        assertEquals(Money.of(200L), event.getDepositAmount());
    }

    @Test
    @DisplayName("发货完成事件携带订单与供应商")
    void deliveryDoneShouldCarryOrderAndSupplier() {
        OrderDeliveryDoneEvent event = new OrderDeliveryDoneEvent(100L, "ORD-1", 11L,
                LocalDateTime.of(2025, 3, 1, 10, 0));
        assertEquals(100L, event.getOrderId());
        assertEquals("ORD-1", event.getOrderNo());
        assertEquals(11L, event.getSupplierId());
    }
}
