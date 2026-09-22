package com.newzkl.platform.base.biz.ai.action.mq;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.goods.model.goods.event.GoodsSaleStateEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 商品售卖状态变更 MQ 消费者
 *
 * <p>监听商品上下架事件，重算相关商品的 C 端可见开关并改写向量元数据；
 * 失败仅记录日志不重试，正确性由兜底任务保证</p>
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_STATE_AI_INDEX_MESSAGE, tag = MQ.Tag.GOODS_SPU_STATE_EVENT)
public class ProductStateChangeConsumer extends AbstractMessageMQPushConsumer<GoodsSaleStateEvent> {

    @Autowired
    private SpuIndexApi spuIndexApi;

    /**
     * 处理商品售卖状态变更事件，刷新相关商品的 C 端可见开关
     *
     * @param event  商品售卖状态变更事件
     * @param extMap 消息扩展参数
     */
    @Override
    public void remoteProcess(GoodsSaleStateEvent event, Map<String, Object> extMap) {
        log.info("收到商品售卖状态变更事件 spuIdList={} newState={}", event.getSpuIdList(), event.getNewState());
        try {
            spuIndexApi.refreshClientPayload(event.getSpuIdList());
        } catch (Exception e) {
            log.error("商品可见开关刷新失败 spuIdList={}", event.getSpuIdList(), e);
        }
    }
}