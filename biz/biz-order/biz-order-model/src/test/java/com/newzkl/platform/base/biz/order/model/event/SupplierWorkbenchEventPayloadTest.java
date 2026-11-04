package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.biz.order.model.support.api.order.RefundPassEvent;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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

}
