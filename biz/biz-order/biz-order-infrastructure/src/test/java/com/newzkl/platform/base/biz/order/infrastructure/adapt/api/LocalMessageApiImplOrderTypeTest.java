package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.support.api.order.RefundPassEvent;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

/**
 * 订单消息订单类型透传测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单消息透传订单类型")
class LocalMessageApiImplOrderTypeTest {

    @Mock
    private MarketApi marketApi;

    @Test
    @DisplayName("退款成功消息透传订单类型")
    void refundPassMessageCarriesOrderType() {
        LocalMessageApiImpl api = new LocalMessageApiImpl(marketApi);
        RefundDTO refund = new RefundDTO();
        refund.setId(201L);
        refund.setOrderId(100L);
        refund.setOrderNo("M100");
        refund.setOrderType(OrderEnum.OrderType.CHANNEL);
        refund.setRefundAmount(Money.of(700L));
        LocalDateTime occurredAt = LocalDateTime.of(2026, 12, 15, 10, 0);
        ArgumentCaptor<RefundPassEvent> captor = ArgumentCaptor.forClass(RefundPassEvent.class);

        try (MockedStatic<MQUtil> mq = mockStatic(MQUtil.class)) {
            api.sendRefundPassMessage(refund, occurredAt);
            mq.verify(() -> MQUtil.send(eq(MQ.Tag.ORDER_REFUND_SUCCESS), captor.capture()));
        }

        RefundPassEvent event = captor.getValue();
        assertEquals(OrderEnum.OrderType.CHANNEL, event.getOrderType());
        assertEquals(201L, event.getId());
        assertEquals(100L, event.getOrderId());
        assertEquals(occurredAt, event.getOccurredAt());
    }
}
