package com.newzkl.platform.base.biz.order.action.mq;

import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.model.event.OrderWxShippingUploadEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 微信小程序发货信息上报消费者
 *
 * <p>整单发货完成 / 已发货改物流时触发。可重试异常(网络 / 微信繁忙)上抛由 MQ 重投;
 * 需人工处理的情形在领域层记 ERROR 日志后正常返回, 不重投。</p>
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_WX_SHIPPING_UPLOAD_MESSAGE, tag = MQ.Tag.ORDER_WX_SHIPPING_UPLOAD)
public class WxShippingUploadConsumer extends AbstractMessageMQPushConsumer<OrderWxShippingUploadEvent> {

    @Autowired
    private OrderService orderService;

    @Override
    public void consume(OrderWxShippingUploadEvent event, Map<String, String> headers, String msgId) throws Exception {
        orderService.wxShippingUpload(event.getOrderNo(), event.isResend());
    }
}
