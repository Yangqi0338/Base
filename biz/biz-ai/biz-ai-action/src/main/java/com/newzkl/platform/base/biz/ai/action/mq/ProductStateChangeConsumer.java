package com.newzkl.platform.base.biz.ai.action.mq;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.index.SpuIndexSyncDomain;
import com.newzkl.platform.base.biz.goods.model.goods.event.GoodsSaleStateEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 商品售卖状态变更消费者
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_STATE_AI_INDEX_MESSAGE, tag = MQ.Tag.GOODS_SPU_STATE_EVENT)
public class ProductStateChangeConsumer extends AbstractMessageMQPushConsumer<GoodsSaleStateEvent> {

    @Autowired
    private SpuIndexSyncDomain spuIndexSyncDomain;

    /**
     * 处理商品售卖状态变更事件，按在架状态维护向量索引
     *
     * @param event  商品售卖状态变更事件
     * @param extMap 消息扩展参数
     */
    @Override
    public void remoteProcess(GoodsSaleStateEvent event, Map<String, Object> extMap) {
        List<Long> spuIdList = event.getSpuIdList();
        if (CollUtil.isEmpty(spuIdList)) {
            return;
        }
        log.info("收到商品售卖状态变更事件 spuIdCount={} newState={}", spuIdList.size(), event.getNewState());
        try {
            Set<Long> onShelfIds = spuIndexSyncDomain.onShelfSpuIds(spuIdList);
            spuIndexSyncDomain.apply(spuIdList, onShelfIds);
        } catch (Exception e) {
            log.error("商品向量索引维护失败 spuIdList={}", spuIdList, e);
        }
    }
}