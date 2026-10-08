package com.newzkl.platform.base.biz.finance.action.mq;

import com.newzkl.platform.base.biz.finance.model.event.SkuOrderWaitEarningVO;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;

import java.util.Map;

/**
 * SKU订单分润结算消费者
 *
 * @author KC
 */
@MQConsumer(consumerGroup = MQ.Tag.SETTLE_MESSAGE, tag = MQ.Tag.SETTLE)
public class SettleSkuOrderEarningsConsumer extends AbstractMessageMQPushConsumer<SkuOrderWaitEarningVO> {

    @Override
    public void remoteProcess(SkuOrderWaitEarningVO message, Map<String, Object> extMap) {
    }
}
