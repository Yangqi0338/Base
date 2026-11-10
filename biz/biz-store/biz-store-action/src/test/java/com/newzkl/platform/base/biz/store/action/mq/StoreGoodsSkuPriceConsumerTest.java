package com.newzkl.platform.base.biz.store.action.mq;

import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.common.ddd.facade.SkuEditEvent;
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
 * 铺货域 SKU 价格变更消费者测试
 *
 * @author KC
 */
@DisplayName("铺货域 SKU 价格变更消费者")
class StoreGoodsSkuPriceConsumerTest {

    private static final Long SPU_ID = 9001L;

    @Test
    @DisplayName("空消息或空商品ID: 跳过")
    void shouldSkipWhenMessageOrSpuMissing() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreGoodsSkuPriceConsumer consumer = consumer(storeGoodsDomain);

        consumer.remoteProcess(null, Map.of());
        consumer.remoteProcess(event(null, true), Map.of());

        verifyNoInteractions(storeGoodsDomain);
    }

    @Test
    @DisplayName("非采购价修改: 直接跳过")
    void shouldSkipWhenPriceUpIsNull() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreGoodsSkuPriceConsumer consumer = consumer(storeGoodsDomain);

        consumer.remoteProcess(event(SPU_ID, null), Map.of());

        verifyNoInteractions(storeGoodsDomain);
    }

    @Test
    @DisplayName("采购价未上涨: 只刷新快照")
    void shouldOnlyRefreshWhenPriceNotUp() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreGoodsSkuPriceConsumer consumer = consumer(storeGoodsDomain);

        consumer.remoteProcess(event(SPU_ID, false), Map.of());

        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        verify(storeGoodsDomain, never()).downByGoodsChange(SPU_ID);
    }

    @Test
    @DisplayName("采购价上涨: 先下架再刷新快照")
    void shouldDownThenRefreshWhenPriceUp() {
        StoreGoodsDomain storeGoodsDomain = mock(StoreGoodsDomain.class);
        StoreGoodsSkuPriceConsumer consumer = consumer(storeGoodsDomain);

        consumer.remoteProcess(event(SPU_ID, true), Map.of());

        InOrder inOrder = inOrder(storeGoodsDomain);
        inOrder.verify(storeGoodsDomain).downByGoodsChange(SPU_ID);
        inOrder.verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
    }

    private StoreGoodsSkuPriceConsumer consumer(StoreGoodsDomain storeGoodsDomain) {
        StoreGoodsSkuPriceConsumer consumer = new StoreGoodsSkuPriceConsumer();
        ReflectionTestUtils.setField(consumer, "storeGoodsDomain", storeGoodsDomain);
        return consumer;
    }

    private SkuEditEvent event(Long spuId, Boolean priceUp) {
        return new SkuEditEvent(spuId, null, List.of(1L), LocalDateTime.now(), priceUp);
    }
}
