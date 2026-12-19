package com.newzkl.platform.base.biz.store.action.mq;

import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.event.StoreOrderPaidEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 门店订单支付成功统计消费者
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.STORE_ORDER_PAID_MESSAGE, tag = MQ.Tag.ORDER_PAY_SUCCESS)
public class StoreOrderPaidConsumer extends AbstractMessageMQPushConsumer<StoreOrderPaidEvent> {

    @Autowired
    private StoreDomain storeDomain;

    @Override
    public void remoteProcess(StoreOrderPaidEvent message, Map<String, Object> extMap) {
        if (message == null) {
            log.warn("[store][pay-stats] 支付成功事件为空, 跳过门店累计统计");
            return;
        }
        if (OrderEnum.OrderType.MEMBER != message.getOrderType()) {
            return;
        }
        if (message.getOrderId() == null || message.getStoreId() == null) {
            log.warn("[store][pay-stats] 支付成功事件缺少订单或门店ID, 跳过累计统计: orderId={}, storeId={}",
                    message.getOrderId(), message.getStoreId());
            return;
        }
        Money payAmount = message.getPayAmount();
        if (Money.isNull(payAmount)) {
            log.warn("[store][pay-stats] 支付成功事件缺少实付金额, 按 0 累加: orderId={}, storeId={}",
                    message.getOrderId(), message.getStoreId());
            payAmount = Money.ZERO;
        }
        storeDomain.increasePayStats(message.getStoreId(), payAmount);
    }
}
