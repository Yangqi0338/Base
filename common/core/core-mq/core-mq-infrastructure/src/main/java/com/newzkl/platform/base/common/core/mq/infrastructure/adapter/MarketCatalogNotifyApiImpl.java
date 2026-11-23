package com.newzkl.platform.base.common.core.mq.infrastructure.adapter;

import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.mq.model.event.MarketCatalogChangedEvent;
import com.newzkl.platform.base.common.core.mq.model.port.MarketCatalogNotifyApi;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 市场目录变更通知实现
 */
@Component
public class MarketCatalogNotifyApiImpl implements MarketCatalogNotifyApi {

    @Override
    public void goodsChanged(Long marketId, List<Long> addedSpuIds, List<Long> removedSpuIds) {
        publish(marketId, MarketCatalogChangedEvent.Relation.GOODS, addedSpuIds, removedSpuIds);
    }

    @Override
    public void suppliersChanged(Long marketId, List<Long> addedSupplierIds, List<Long> removedSupplierIds) {
        publish(marketId, MarketCatalogChangedEvent.Relation.SUPPLIER, addedSupplierIds, removedSupplierIds);
    }

    private void publish(Long marketId, MarketCatalogChangedEvent.Relation relation,
                         List<Long> addedIds, List<Long> removedIds) {
        if (addedIds.isEmpty() && removedIds.isEmpty()) {
            return;
        }
        MarketCatalogChangedEvent event = new MarketCatalogChangedEvent();
        event.setMarketId(marketId);
        event.setRelation(relation);
        event.setAddedIds(List.copyOf(addedIds));
        event.setRemovedIds(List.copyOf(removedIds));
        event.setOccurredAt(LocalDateTime.now());
        MQUtil.send(MQ.Tag.MARKET_CATALOG_CHANGED, event);
    }
}
