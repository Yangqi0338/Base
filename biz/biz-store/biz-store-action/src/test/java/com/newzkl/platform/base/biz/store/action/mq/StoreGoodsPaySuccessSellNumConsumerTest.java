package com.newzkl.platform.base.biz.store.action.mq;

import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * 铺货支付成功消费者门店回填测试
 *
 * <p>商品行来自 sku_order, 本身不持久化门店; 消费者必须用消息级 storeId 回填后再累加</p>
 */
@DisplayName("铺货支付成功消费者")
class StoreGoodsPaySuccessSellNumConsumerTest {

    @Test
    @DisplayName("用消息级门店回填商品行")
    void remoteProcess_shouldFillStoreIdFromEvent() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreDomain storeDomain = mock(StoreDomain.class);
        StoreGoodsPaySuccessSellNumConsumer consumer = consumer(storeGoodsDomain, storeDomain);
        SkuOrderMessageVO item = item(1L, 2);
        GoodsPaySuccessEvent event = event(7L, item);

        consumer.remoteProcess(event, Map.of());

        assertEquals(7L, item.getStoreId());
        verify(storeGoodsDomain).increaseSellNum(List.of(item));
        verify(storeDomain).increaseTotalSellNum(List.of(item));
    }

    @Test
    @DisplayName("消息级门店为空时不伪造门店")
    void remoteProcess_shouldKeepNullWhenEventStoreMissing() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreDomain storeDomain = mock(StoreDomain.class);
        StoreGoodsPaySuccessSellNumConsumer consumer = consumer(storeGoodsDomain, storeDomain);
        SkuOrderMessageVO item = item(1L, 2);
        GoodsPaySuccessEvent event = event(null, item);

        consumer.remoteProcess(event, Map.of());

        assertNull(item.getStoreId());
        verify(storeGoodsDomain).increaseSellNum(List.of(item));
        verify(storeDomain).increaseTotalSellNum(List.of(item));
    }

    private StoreGoodsPaySuccessSellNumConsumer consumer(StoreGoodsDomain storeGoodsDomain, StoreDomain storeDomain) {
        StoreGoodsPaySuccessSellNumConsumer consumer = new StoreGoodsPaySuccessSellNumConsumer();
        ReflectionTestUtils.setField(consumer, "storeGoodsDomain", storeGoodsDomain);
        ReflectionTestUtils.setField(consumer, "storeDomain", storeDomain);
        return consumer;
    }

    private GoodsPaySuccessEvent event(Long storeId, SkuOrderMessageVO item) {
        GoodsPaySuccessEvent event = new GoodsPaySuccessEvent();
        event.setOrderId(99L);
        event.setStoreId(storeId);
        event.setSkuOrderList(List.of(item));
        return event;
    }

    private SkuOrderMessageVO item(Long spuId, Integer count) {
        SkuOrderMessageVO item = new SkuOrderMessageVO();
        item.setSpuId(spuId);
        item.setCount(count);
        return item;
    }
}
