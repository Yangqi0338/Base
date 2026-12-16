package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.order.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderSkuInfo;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 订单支付成功售出事件的供应商归属投影测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单支付成功售出事件: 供应商归属")
class LocalMessageApiImplPublishOrderGoodsSoldTest {

    @Mock
    private MarketApi marketApi;

    @Mock
    private ISpuFacade spuFacade;

    private LocalMessageApiImpl localMessageApi;

    @BeforeEach
    void setUp() {
        localMessageApi = new LocalMessageApiImpl(marketApi);
        ReflectionTestUtils.setField(localMessageApi, "spuFacade", spuFacade);
    }

    @Test
    @DisplayName("SKU supplierId 为空时取 SPU 快照供应商")
    void shouldFallbackSupplierIdFromSpuSnapshot() {
        when(marketApi.queryMarketIdsBySpuIds(any())).thenReturn(Map.of());
        when(spuFacade.spuPage(any())).thenReturn(new Page<>());

        OrderRes orderRes = new OrderRes();
        orderRes.setId(1L);
        orderRes.setOrderNo("ORDER-1");
        orderRes.setMemberId(9L);
        orderRes.setVideoId(77L);
        orderRes.setBizType("appmarket:activity");
        orderRes.setBizParam("{\"appId\":123}");
        orderRes.setAmount(new OrderAmountVO());
        SkuOrderVO skuOrder = new SkuOrderVO();
        skuOrder.setId(100L);
        skuOrder.setSpuId(10L);
        skuOrder.setSkuId(20L);
        skuOrder.setSupplierId(null);
        skuOrder.setSkuInfo(new OrderSkuInfo());
        OrderSpuInfo spuInfo = new OrderSpuInfo();
        spuInfo.setSupplierId(11L);
        skuOrder.setSpuInfo(spuInfo);
        skuOrder.setAmount(new OrderAmountVO());
        orderRes.setSkuOrderList(List.of(skuOrder));

        ArgumentCaptor<OrderGoodsSoldEvent> eventCaptor = ArgumentCaptor.forClass(OrderGoodsSoldEvent.class);
        try (MockedStatic<MQUtil> mq = mockStatic(MQUtil.class)) {
            localMessageApi.publishOrderGoodsSold(orderRes, LocalDateTime.of(2025, 3, 1, 10, 30));
            mq.verify(() -> MQUtil.send(eq(MQ.Tag.ORDER_PAY_SUCCESS), eventCaptor.capture()));
        }

        assertEquals(11L, eventCaptor.getValue().getOrderItemList().getFirst().getSupplierId());
        assertEquals(77L, eventCaptor.getValue().getVideoId());
        assertEquals("appmarket:activity", eventCaptor.getValue().getBizType(), "事件应透传业务类型");
        assertEquals("{\"appId\":123}", eventCaptor.getValue().getBizParam(), "事件应透传业务参数");
    }
}
