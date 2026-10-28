package com.newzkl.platform.base.biz.goods.action.mq;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 商品支付成功销量累加消费者
 *
 * <p>消费 {@code GOODS_ORDER_PAY_SUCCESS}: 按订单商品行聚合到 SPU 并累加 {@code spu.sell_num},
 * 只增不减; 退款不处理</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SELL_NUM_MESSAGE, tag = MQ.Tag.GOODS_ORDER_PAY_SUCCESS)
public class GoodsPaySuccessSellNumConsumer extends AbstractMessageMQPushConsumer<GoodsPaySuccessEvent> {

    @Autowired
    private SpuDomain spuDomain;

    @Override
    public void remoteProcess(GoodsPaySuccessEvent message, Map<String, Object> extMap) {
        if (message == null || CollUtil.isEmpty(message.getSkuOrderList())) {
            log.warn("[goods][sell-num] 支付成功事件缺少商品行, 跳过销量累加: orderId={}",
                    message == null ? null : message.getOrderId());
            return;
        }
        log.info("[goods][sell-num] 支付成功销量累加, orderId={}, itemCount={}",
                message.getOrderId(), message.getSkuOrderList().size());
        spuDomain.increaseSellNum(message.getSkuOrderList());
        log.info("[goods][sell-num] 支付成功销量累加完成, orderId={}", message.getOrderId());
    }
}
