package com.newzkl.platform.base.biz.store.action.mq;

import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsChangeEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 铺货域商品变更事件消费者
 *
 * <p>消费 {@code goods:change}: 先按 SPU 刷新铺货采购价快照; 采购价严格上涨时
 * 再把该商品下已上架铺货行下架为「商品信息变更下架」。</p>
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.STORE_GOODS_CHANGE_MESSAGE, tag = MQ.Tag.GOODS_CHANGE_EVENT)
public class StoreGoodsChangeConsumer extends AbstractMessageMQPushConsumer<GoodsChangeEvent> {

    @Autowired
    private StoreGoodsDomain storeGoodsDomain;

    @Override
    public void remoteProcess(GoodsChangeEvent message, Map<String, Object> extMap) {
        if (message == null || message.getSpuId() == null) {
            log.warn("[store][goods-change] 商品变更事件缺少商品主键, 跳过消费: {}", message);
            return;
        }
        Long spuId = message.getSpuId();
        // 先刷新采购价快照, 再按上涨标记联动下架
        storeGoodsDomain.refreshSnapshot(spuId);
        if (Boolean.TRUE.equals(message.getPriceUp())) {
            storeGoodsDomain.downByGoodsChange(spuId);
        }
        log.info("[store][goods-change] 商品变更事件消费完成 spuId={} changeType={} priceUp={}",
                spuId, message.getChangeType(), message.getPriceUp());
    }
}
