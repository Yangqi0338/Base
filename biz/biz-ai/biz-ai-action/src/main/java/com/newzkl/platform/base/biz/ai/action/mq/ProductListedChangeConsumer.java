package com.newzkl.platform.base.biz.ai.action.mq;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.market.model.distribution.event.SpuListedChangeEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 铺货可见性变更 MQ 消费者
 *
 * <p>监听铺货上架/下架/取消选品/删除/恢复事件，重算相关商品的 C 端可见开关并改写向量元数据；
 * 失败仅记录日志不重试，正确性由兜底任务保证</p>
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_LISTED_CHANGE_AI_INDEX_MESSAGE,
        tag = MQ.Tag.GOODS_SPU_LISTED_CHANGE)
public class ProductListedChangeConsumer extends AbstractMessageMQPushConsumer<SpuListedChangeEvent> {

    @Autowired
    private SpuIndexApi spuIndexApi;

    /**
     * 处理铺货可见性变更事件，刷新相关商品的 C 端可见开关
     *
     * @param event  铺货可见性变更事件
     * @param extMap 消息扩展参数
     */
    @Override
    public void remoteProcess(SpuListedChangeEvent event, Map<String, Object> extMap) {
        log.info("收到铺货可见性变更事件 spuIdCount={}", event.getSpuIdList() == null ? 0 : event.getSpuIdList().size());
        try {
            spuIndexApi.refreshClientPayload(event.getSpuIdList());
        } catch (Exception e) {
            log.error("铺货可见性刷新失败 spuIdList={}", event.getSpuIdList(), e);
        }
    }
}