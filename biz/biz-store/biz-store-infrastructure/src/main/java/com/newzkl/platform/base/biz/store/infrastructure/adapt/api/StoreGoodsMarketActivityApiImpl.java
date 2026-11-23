package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.mq.model.event.StoreGoodsMarketActivityEvent;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreGoodsMarketActivityApi;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 市场来源商品上架通知实现
 */
@Component
public class StoreGoodsMarketActivityApiImpl implements StoreGoodsMarketActivityApi {

    @Override
    public void listed(Long storeGoodsId, Long marketId, LocalDateTime occurredAt) {
        StoreGoodsMarketActivityEvent event = new StoreGoodsMarketActivityEvent();
        event.setStoreGoodsId(storeGoodsId);
        event.setMarketId(marketId);
        event.setOccurredAt(occurredAt);
        MQUtil.send(MQ.Tag.STORE_GOODS_MARKET_ACTIVITY, event);
    }
}
