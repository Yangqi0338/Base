package com.newzkl.platform.base.biz.finance.action.mq;

import com.newzkl.platform.base.biz.finance.model.event.LevelUpSuccessEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;

import java.util.Map;

/**
 * 账户升级成功消费者
 *
 * @author KC
 */
@MQConsumer(consumerGroup = MQ.Tag.LEVEL_UP_SUCCESS_MESSAGE, tag = MQ.Tag.LEVEL_UP_SUCCESS)
public class LevelUpSuccessConsumer extends AbstractMessageMQPushConsumer<LevelUpSuccessEvent> {

    @Override
    public void remoteProcess(LevelUpSuccessEvent message, Map<String, Object> extMap) {
    }
}
