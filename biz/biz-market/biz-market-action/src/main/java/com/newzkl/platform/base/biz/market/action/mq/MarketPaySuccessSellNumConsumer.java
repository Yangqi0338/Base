package com.newzkl.platform.base.biz.market.action.mq;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 市场支付成功销量累加消费者
 *
 * <p>消费 {@code GOODS_ORDER_PAY_SUCCESS}: 按订单商品行归属市场累加 {@code market.sell_num},
 * 只增不减; 退款不处理</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.MARKET_SELL_NUM_MESSAGE, tag = MQ.Tag.GOODS_ORDER_PAY_SUCCESS)
public class MarketPaySuccessSellNumConsumer extends AbstractMessageMQPushConsumer<GoodsPaySuccessEvent> {

    @Autowired
    private MarketDomain marketDomain;

    @Override
    public void remoteProcess(GoodsPaySuccessEvent message, Map<String, Object> extMap) {
        if (message == null || CollUtil.isEmpty(message.getSkuOrderList())) {
            log.warn("[market][sell-num] 支付成功事件缺少商品行, 跳过市场销量累加: orderId={}",
                    message == null ? null : message.getOrderId());
            return;
        }
        int quantityTotal = message.getSkuOrderList().stream()
                .filter(item -> item != null && item.getCount() != null && item.getCount() > 0)
                .mapToInt(SkuOrderMessageVO::getCount)
                .sum();
        log.info("[market][sell-num] 支付成功市场销量累加, orderId={}, skuOrderLineCount={}, quantityTotal={}",
                message.getOrderId(), message.getSkuOrderList().size(), quantityTotal);
        marketDomain.increaseSellNum(message.getSkuOrderList());
        log.info("[market][sell-num] 支付成功市场销量累加完成, orderId={}", message.getOrderId());
    }
}
