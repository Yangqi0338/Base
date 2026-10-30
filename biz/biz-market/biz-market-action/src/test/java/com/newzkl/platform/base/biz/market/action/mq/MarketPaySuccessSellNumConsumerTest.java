package com.newzkl.platform.base.biz.market.action.mq;

import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 市场支付成功消费者测试
 *
 * @author KC
 */
class MarketPaySuccessSellNumConsumerTest {

    @Test
    @DisplayName("支付成功事件委托市场领域累加")
    void remoteProcess_shouldDelegateToMarketDomain() {
        MarketDomain marketDomain = mock(MarketDomain.class);
        MarketPaySuccessSellNumConsumer consumer = consumer(marketDomain);
        SkuOrderMessageVO item = new SkuOrderMessageVO();
        item.setSpuId(1L);
        item.setCount(2);
        GoodsPaySuccessEvent event = new GoodsPaySuccessEvent();
        event.setOrderId(99L);
        event.setSkuOrderList(List.of(item));

        consumer.remoteProcess(event, Map.of());

        verify(marketDomain).increaseSellNum(List.of(item));
    }

    @Test
    @DisplayName("空商品行不触发累加")
    void remoteProcess_shouldSkipEmptyItems() {
        MarketDomain marketDomain = mock(MarketDomain.class);
        MarketPaySuccessSellNumConsumer consumer = consumer(marketDomain);
        GoodsPaySuccessEvent event = new GoodsPaySuccessEvent();
        event.setOrderId(99L);

        consumer.remoteProcess(event, Map.of());

        verifyNoInteractions(marketDomain);
    }

    private MarketPaySuccessSellNumConsumer consumer(MarketDomain marketDomain) {
        MarketPaySuccessSellNumConsumer consumer = new MarketPaySuccessSellNumConsumer();
        ReflectionTestUtils.setField(consumer, "marketDomain", marketDomain);
        return consumer;
    }
}
