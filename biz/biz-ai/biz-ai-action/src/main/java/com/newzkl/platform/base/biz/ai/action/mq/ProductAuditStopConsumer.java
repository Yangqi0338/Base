package com.newzkl.platform.base.biz.ai.action.mq;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuAuditEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

/**
 * 商品审核终止 MQ 消费者
 *
 * <p>审核终止属终态，商品不再对外可见，直接摘除向量索引；失败仅记录日志不重试</p>
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_AUDIT_STOP_AI_INDEX_MESSAGE,
        tag = MQ.Tag.GOODS_SPU_AUDIT_STOP)
public class ProductAuditStopConsumer extends AbstractMessageMQPushConsumer<SpuAuditEvent> {

    @Autowired
    private SpuIndexApi spuIndexApi;

    /**
     * 处理商品审核终止事件，摘除该商品的向量索引
     *
     * @param event  商品审核事件
     * @param extMap 消息扩展参数
     */
    @Override
    public void remoteProcess(SpuAuditEvent event, Map<String, Object> extMap) {
        log.info("收到商品审核终止事件，摘除向量索引 spuId={}", event.getSpuId());
        try {
            spuIndexApi.removeProducts(List.of(event.getSpuId()));
        } catch (Exception e) {
            log.error("商品向量索引摘除失败 spuId={}", event.getSpuId(), e);
        }
    }
}