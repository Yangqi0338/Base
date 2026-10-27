package com.newzkl.platform.base.biz.order.application.rpc;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.CommitOrder;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderIdRpcQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderVO;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 支付成功事件商品行查询测试
 *
 * <p>商品域与铺货域销量累加的输入来自订单商品行, 必须带出门店维度</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单商品行消息查询")
class OrderFacadeImplSkuOrderMessagesTest {

    @Mock
    private OrderService orderService;
    @Mock
    private OrderDomain orderDomain;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private QueryService queryService;
    @Mock
    private CommitOrder commitOrder;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RefundRepository refundRepository;

    private OrderFacadeImpl facade() {
        return new OrderFacadeImpl(orderService, orderDomain, localMessageApi, queryService, commitOrder,
                goodsApi, orderRepository, refundRepository);
    }

    @Test
    @DisplayName("按订单主键返回商品行并带出门店")
    void listSkuOrderMessages_shouldMapSkuItemsWithStoreId() {
        SkuOrderVO skuOrder = new SkuOrderVO();
        skuOrder.setSpuId(11L);
        skuOrder.setSkuId(22L);
        skuOrder.setCount(3);
        skuOrder.setStoreId(33L);
        skuOrder.setSupplierId(44L);
        OrderRes orderRes = new OrderRes();
        orderRes.setId(99L);
        orderRes.setSkuOrderList(List.of(skuOrder));
        when(orderDomain.orderAggVO(any(OrderQuery.class))).thenReturn(orderRes);

        List<SkuOrderMessageVO> messages = facade().listSkuOrderMessages(OrderIdRpcQuery.of(List.of(99L)));

        assertEquals(1, messages.size());
        SkuOrderMessageVO message = messages.get(0);
        assertEquals(11L, message.getSpuId());
        assertEquals(22L, message.getSkuId());
        assertEquals(3, message.getCount());
        assertEquals(33L, message.getStoreId());
        assertEquals(44L, message.getSupplierId());
        ArgumentCaptor<OrderQuery> queryCaptor = ArgumentCaptor.forClass(OrderQuery.class);
        verify(orderDomain).orderAggVO(queryCaptor.capture());
        assertEquals(List.of(99L), queryCaptor.getValue().getOrderIdList());
    }

    @Test
    @DisplayName("空订单主键直接返回空列表")
    void listSkuOrderMessages_shouldReturnEmptyWhenQueryBlank() {
        assertTrue(facade().listSkuOrderMessages(OrderIdRpcQuery.of(List.of())).isEmpty());

        verify(orderDomain, never()).orderAggVO(any(OrderQuery.class));
    }

    @Test
    @DisplayName("按订单主键返回归属门店")
    void getOrderStoreId_shouldMapOrderStore() {
        OrderVO order = new OrderVO();
        order.setId(99L);
        order.setStoreId(33L);
        Page<OrderVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(order));
        when(orderDomain.orderPage(any(OrderQuery.class))).thenReturn(page);

        Map<Long, Long> storeIds = facade().getOrderStoreId(OrderIdRpcQuery.of(List.of(99L)));

        assertEquals(33L, storeIds.get(99L));
    }

    @Test
    @DisplayName("空订单主键不查询订单")
    void getOrderStoreId_shouldReturnEmptyWhenQueryBlank() {
        assertTrue(facade().getOrderStoreId(OrderIdRpcQuery.of(List.of())).isEmpty());

        verify(orderDomain, never()).orderPage(any(OrderQuery.class));
    }
}
