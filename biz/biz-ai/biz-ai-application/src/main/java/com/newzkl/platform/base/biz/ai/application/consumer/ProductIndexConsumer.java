package com.newzkl.platform.base.biz.ai.application.consumer;

import com.newzkl.platform.base.biz.ai.domain.index.ProductIndexDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuAuditEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 商品索引 MQ 消费者
 *
 * <p>监听商品审核通过事件，异步索引商品到 Qdrant 向量库。</p>
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_AUDIT_PASS_AI_INDEX_MESSAGE, tag = MQ.Tag.GOODS_SPU_AUDIT_PASS)
public class ProductIndexConsumer extends AbstractMessageMQPushConsumer<SpuAuditEvent> {

    @Autowired
    private ProductIndexDomain productIndexDomain;

    @Override
    public void remoteProcess(SpuAuditEvent event, Map<String, Object> extMap) {
        log.info("收到商品审核通过事件 spuId={} accountId={}", event.getSpuId(), event.getAccountId());
        try {
            productIndexDomain.indexProduct(event.getSpuId());
        } catch (Exception e) {
            log.error("商品索引失败 spuId={}", event.getSpuId(), e);
            // 不抛异常，避免 MQ 重试（索引失败不影响主流程）
        }
    }
}