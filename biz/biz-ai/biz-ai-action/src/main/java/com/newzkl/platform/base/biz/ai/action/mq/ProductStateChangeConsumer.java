package com.newzkl.platform.base.biz.ai.action.mq;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.GoodsCatalogApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.ai.model.goods.SpuSnapshot;
import com.newzkl.platform.base.biz.goods.model.goods.event.GoodsSaleStateEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品售卖状态变更 MQ 消费者
 *
 * <p>监听商品上下架事件，按商品实时在架状态维护向量索引：在架补齐缺失的索引，非在架摘除已有索引；
 * 以在架判定结果为准而非事件携带的新状态，避免在架口径分散在多处；
 * 索引的建与删均由索引端口先判存在再动作，重复事件不重复消耗 Embedding；
 * 失败仅记录日志不重试，正确性由索引对齐任务兜底</p>
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_STATE_AI_INDEX_MESSAGE, tag = MQ.Tag.GOODS_SPU_STATE_EVENT)
public class ProductStateChangeConsumer extends AbstractMessageMQPushConsumer<GoodsSaleStateEvent> {

    @Autowired
    private SpuIndexApi spuIndexApi;

    @Autowired
    private GoodsCatalogApi goodsCatalogApi;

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
            Set<Long> onShelfIds = goodsCatalogApi.listSnapshots(spuIdList).stream()
                    .filter(SpuSnapshot::isOnShelf)
                    .map(snapshot -> snapshot.getIndexSource().getSpuId())
                    .collect(Collectors.toSet());
            List<Long> onShelfList = new ArrayList<>();
            List<Long> offShelfList = new ArrayList<>();
            for (Long spuId : spuIdList) {
                (onShelfIds.contains(spuId) ? onShelfList : offShelfList).add(spuId);
            }
            spuIndexApi.indexIfAbsent(onShelfList);
            spuIndexApi.removeIfExists(offShelfList);
        } catch (Exception e) {
            log.error("商品向量索引维护失败 spuIdList={}", spuIdList, e);
        }
    }
}