package com.newzkl.platform.base.biz.store.action.mq;

import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.SkuEditEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 铺货域 SKU 价格变更事件消费者
 *
 * <p>消费 {@code goods:sku:price}: 采购价严格上涨时先把该商品已上架铺货行下架为「商品信息变更下架」,
 * 再刷新铺货采购价快照; 采购价持平/下降只刷新快照; 非采购价修改(如审核期改价)直接跳过</p>
 *
 * @author KC
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.STORE_GOODS_SKU_PRICE_MESSAGE, tag = MQ.Tag.GOODS_SKU_PRICE_EVENT)
public class StoreGoodsSkuPriceConsumer extends AbstractMessageMQPushConsumer<SkuEditEvent> {

    @Autowired
    private StoreGoodsDomain storeGoodsDomain;

    @Override
    public void remoteProcess(SkuEditEvent message, Map<String, Object> extMap) {
        if (message == null || message.getSpuId() == null) {
            log.warn("[store][sku-price] 事件缺少商品主键, 跳过消费: {}", message);
            return;
        }
        if (message.getPriceUp() == null) {
            log.info("[store][sku-price] 非采购价修改事件, 跳过 spuId={}", message.getSpuId());
            return;
        }
        Long spuId = message.getSpuId();
        // 先下架缩短渠道按旧价售卖的窗口, 再刷新快照; 两步各自幂等
        if (Boolean.TRUE.equals(message.getPriceUp())) {
            storeGoodsDomain.downByGoodsChange(spuId);
        }
        storeGoodsDomain.refreshSnapshot(spuId);
        log.info("[store][sku-price] 价格变更事件消费完成 spuId={} priceUp={}",
                spuId, message.getPriceUp());
    }
}
