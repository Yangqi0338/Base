package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.model.event.ChannelIncomeEvent;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

/**
 * 渠道商结算收益事件透传订单类型测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("渠道商结算收益消息")
class MessageApiImplChannelIncomeTest {

    @Test
    @DisplayName("消息携带订单类型")
    void channelIncomeCarriesOrderType() {
        MessageApiImpl api = new MessageApiImpl();
        ArgumentCaptor<ChannelIncomeEvent> captor = ArgumentCaptor.forClass(ChannelIncomeEvent.class);

        try (MockedStatic<MQUtil> mq = mockStatic(MQUtil.class)) {
            api.publishChannelIncome(10L, 100L, "S100", Money.of(6000L), OrderEnum.OrderType.MEMBER);
            mq.verify(() -> MQUtil.send(eq(MQ.Tag.FINANCE_CHANNEL_INCOME), captor.capture()));
        }

        ChannelIncomeEvent event = captor.getValue();
        assertEquals(10L, event.getAccountId());
        assertEquals(100L, event.getOrderId());
        assertEquals("S100", event.getSettleOrderNo());
        assertEquals(6000L, event.getAmount().getCent());
        assertEquals(OrderEnum.OrderType.MEMBER, event.getOrderType());
    }
}
