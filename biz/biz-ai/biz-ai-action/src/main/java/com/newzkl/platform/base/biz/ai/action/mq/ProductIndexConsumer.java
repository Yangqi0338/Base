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
 * 商品索引 MQ 消费者
 *
 * <p>监听商品审核通过事件，异步索引商品到向量库，失败仅记录日志不重试（索引失败不影响主流程）</p>
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_AUDIT_PASS_AI_INDEX_MESSAGE, tag = MQ.Tag.GOODS_SPU_AUDIT_PASS)
public class ProductIndexConsumer extends AbstractMessageMQPushConsumer<SpuAuditEvent> {

    @Autowired
    private SpuIndexApi spuIndexApi;

    /**
     * 处理商品审核通过事件，索引该商品到向量库
     *
     * @param event  商品审核通过事件
     * @param extMap 消息扩展参数
     */
    @Override
    public void remoteProcess(SpuAuditEvent event, Map<String, Object> extMap) {
        log.info("收到商品审核通过事件 spuId={} accountId={}", event.getSpuId(), event.getAccountId());
        try {
            spuIndexApi.indexProducts(List.of(event.getSpuId()));
        } catch (Exception e) {
            log.error("商品索引失败 spuId={}", event.getSpuId(), e);
            // 不抛异常，避免 MQ 重试（索引失败不影响主流程）
        }
    }
}