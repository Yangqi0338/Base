package com.newzkl.platform.base.biz.store.action.mq;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.event.StoreOrderPaidEvent;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.domain.LocalMessageDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumerHandler;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 门店订单支付成功统计消费者测试
 */
@DisplayName("门店订单支付成功统计消费者")
class StoreOrderPaidConsumerTest {

    @Test
    @DisplayName("会员订单按门店累加订单数与实付金额")
    void remoteProcess_shouldAccumulateMemberOrder() {
        StoreDomain storeDomain = mock(StoreDomain.class);
        StoreOrderPaidConsumer consumer = consumer(storeDomain);
        StoreOrderPaidEvent event = event(OrderEnum.OrderType.MEMBER, 7L, Money.of("88.50"));

        consumer.remoteProcess(event, Map.of());

        verify(storeDomain).increasePayStats(7L, Money.of("88.50"));
    }

    @Test
    @DisplayName("渠道商采购单不计入")
    void remoteProcess_shouldSkipChannelPurchaseOrder() {
        StoreDomain storeDomain = mock(StoreDomain.class);
        StoreOrderPaidConsumer consumer = consumer(storeDomain);
        StoreOrderPaidEvent event = event(OrderEnum.OrderType.CHANNEL, 7L, Money.of("88.50"));

        consumer.remoteProcess(event, Map.of());

        verify(storeDomain, never()).increasePayStats(any(), any());
    }

    @Test
    @DisplayName("订单或门店缺失时跳过")
    void remoteProcess_shouldSkipMissingOrderOrStore() {
        StoreDomain storeDomain = mock(StoreDomain.class);
        StoreOrderPaidConsumer consumer = consumer(storeDomain);
        StoreOrderPaidEvent missingOrder = event(OrderEnum.OrderType.MEMBER, 7L, Money.of("1.00"));
        missingOrder.setOrderId(null);
        StoreOrderPaidEvent missingStore = event(OrderEnum.OrderType.MEMBER, null, Money.of("1.00"));

        consumer.remoteProcess(missingOrder, Map.of());
        consumer.remoteProcess(missingStore, Map.of());
        consumer.remoteProcess(null, Map.of());

        verify(storeDomain, never()).increasePayStats(any(), any());
    }

    @Test
    @DisplayName("实付金额为空时按零累加订单数")
    void remoteProcess_shouldUseZeroWhenPayAmountMissing() {
        StoreDomain storeDomain = mock(StoreDomain.class);
        StoreOrderPaidConsumer consumer = consumer(storeDomain);
        StoreOrderPaidEvent event = event(OrderEnum.OrderType.MEMBER, 7L, null);

        consumer.remoteProcess(event, Map.of());

        verify(storeDomain).increasePayStats(7L, Money.ZERO);
    }

    @Test
    @DisplayName("订单域支付成功负载按字段名反序列化")
    void deserialization_shouldMatchOrderGoodsSoldPayloadFields() {
        String payload = "{\"orderId\":99,\"orderNo\":\"NO-1\",\"storeId\":7,"
                + "\"orderType\":1,\"payAmount\":\"88.50\",\"occurredAt\":\"2026-12-17T10:00:00\"}";

        StoreOrderPaidEvent event = JSONUtil.toBean(payload, StoreOrderPaidEvent.class);

        assertEquals(99L, event.getOrderId());
        assertEquals(7L, event.getStoreId());
        assertEquals(OrderEnum.OrderType.MEMBER, event.getOrderType());
        assertEquals(Money.of("88.50"), event.getPayAmount());
    }

    @Test
    @DisplayName("重复投递同一本地消息只累加一次")
    void duplicateLocalMessage_shouldInvokeRemoteProcessOnce() {
        StoreDomain storeDomain = mock(StoreDomain.class);
        StoreOrderPaidConsumer consumer = consumer(storeDomain);
        LocalMessageDomain localMessageDomain = mock(LocalMessageDomain.class);
        when(localMessageDomain.exists(100L)).thenReturn(true);
        when(localMessageDomain.claim(100L, MQ.Tag.STORE_ORDER_PAID_MESSAGE)).thenReturn(true, false);
        AbstractMessageMQPushConsumerHandler handler = new AbstractMessageMQPushConsumerHandler(localMessageDomain);
        StoreOrderPaidEvent event = event(OrderEnum.OrderType.MEMBER, 7L, Money.of("20.00"));

        handler.handle(event, 100L, Map.of(), consumer);
        handler.handle(event, 100L, Map.of(), consumer);

        verify(storeDomain, times(1)).increasePayStats(7L, Money.of("20.00"));
        verify(localMessageDomain, times(1)).consumeSuccess(anyLong(), any());
    }

    private StoreOrderPaidConsumer consumer(StoreDomain storeDomain) {
        StoreOrderPaidConsumer consumer = new StoreOrderPaidConsumer();
        consumer.setConsumerGroup(MQ.Tag.STORE_ORDER_PAID_MESSAGE);
        ReflectionTestUtils.setField(consumer, "storeDomain", storeDomain);
        return consumer;
    }

    private StoreOrderPaidEvent event(OrderEnum.OrderType orderType, Long storeId, Money payAmount) {
        StoreOrderPaidEvent event = new StoreOrderPaidEvent();
        event.setOrderId(99L);
        event.setStoreId(storeId);
        event.setOrderType(orderType);
        event.setPayAmount(payAmount);
        return event;
    }
}
