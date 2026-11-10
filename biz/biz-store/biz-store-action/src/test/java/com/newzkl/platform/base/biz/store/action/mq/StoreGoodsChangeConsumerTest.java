package com.newzkl.platform.base.biz.store.action.mq;

import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.common.ddd.facade.GoodsChangeEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 铺货域商品变更消费者测试
 *
 * @author KC
 */
@DisplayName("铺货域商品变更消费者")
class StoreGoodsChangeConsumerTest {

    private static final Long SPU_ID = 9001L;

    @Test
    @DisplayName("空消息或空商品ID: 跳过")
    void shouldSkipWhenMessageOrSpuMissing() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreGoodsChangeConsumer consumer = consumer(storeGoodsDomain);

        consumer.remoteProcess(null, Map.of());
        consumer.remoteProcess(event(null, true), Map.of());

        verifyNoInteractions(storeGoodsDomain);
    }

    @Test
    @DisplayName("采购价未上涨: 只刷新快照")
    void shouldOnlyRefreshWhenPriceNotUp() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreGoodsChangeConsumer consumer = consumer(storeGoodsDomain);

        consumer.remoteProcess(event(SPU_ID, false), Map.of());

        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        verify(storeGoodsDomain, never()).downByGoodsChange(SPU_ID);
    }

    @Test
    @DisplayName("上涨标记缺失: 只刷新快照")
    void shouldOnlyRefreshWhenPriceUpMissing() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreGoodsChangeConsumer consumer = consumer(storeGoodsDomain);

        consumer.remoteProcess(event(SPU_ID, null), Map.of());

        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        verify(storeGoodsDomain, never()).downByGoodsChange(SPU_ID);
    }

    @Test
    @DisplayName("采购价上涨: 先刷新快照再下架")
    void shouldRefreshThenDownWhenPriceUp() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreGoodsChangeConsumer consumer = consumer(storeGoodsDomain);

        consumer.remoteProcess(event(SPU_ID, true), Map.of());

        InOrder inOrder = inOrder(storeGoodsDomain);
        inOrder.verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        inOrder.verify(storeGoodsDomain).downByGoodsChange(SPU_ID);
    }

    private StoreGoodsChangeConsumer consumer(StoreGoodsDomain storeGoodsDomain) {
        StoreGoodsChangeConsumer consumer = new StoreGoodsChangeConsumer();
        ReflectionTestUtils.setField(consumer, "storeGoodsDomain", storeGoodsDomain);
        return consumer;
    }

    private GoodsChangeEvent event(Long spuId, Boolean priceUp) {
        return new GoodsChangeEvent(spuId, GoodsChangeEvent.ChangeType.PURCHASE_PRICE.getCode(),
                priceUp, List.of(1L), LocalDateTime.now());
    }
}
