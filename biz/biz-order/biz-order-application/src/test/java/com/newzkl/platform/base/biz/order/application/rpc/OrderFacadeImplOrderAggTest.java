package com.newzkl.platform.base.biz.order.application.rpc;

import com.newzkl.platform.base.biz.order.application.service.CommitOrder;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderAggRpcRes;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderIdRpcQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单整单聚合查询测试
 *
 * <p>支付成功事件需要一次拿到订单级门店与商品行, 避免重复订单查询;
 * facade 出参必须是自带模型, 不暴露订单域内部 model</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单整单聚合查询")
class OrderFacadeImplOrderAggTest {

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
    @Mock
    private SettleRepository settleRepository;

    private OrderFacadeImpl facade() {
        return new OrderFacadeImpl(orderService, orderDomain, localMessageApi, queryService, commitOrder,
                goodsApi, orderRepository, refundRepository, settleRepository, null);
    }

    @Test
    @DisplayName("按订单主键返回订单级门店与商品行")
    void orderAggVO_shouldReturnStoreAndSkuItems() {
        SkuOrderVO skuOrder = new SkuOrderVO();
        skuOrder.setSpuId(11L);
        skuOrder.setSkuId(22L);
        skuOrder.setCount(3);
        OrderRes orderRes = new OrderRes();
        orderRes.setId(99L);
        orderRes.setStoreId(33L);
        orderRes.setSkuOrderList(List.of(skuOrder));
        when(orderDomain.orderAggVO(any(OrderQuery.class))).thenReturn(orderRes);

        OrderAggRpcRes result = facade().orderAggVO(OrderIdRpcQuery.of(List.of(99L)));

        assertEquals(99L, result.getOrderId());
        assertEquals(33L, result.getStoreId());
        assertEquals(1, result.getSkuOrderList().size());
        SkuOrderMessageVO item = result.getSkuOrderList().get(0);
        assertEquals(11L, item.getSpuId());
        assertEquals(22L, item.getSkuId());
        assertEquals(3, item.getCount());
        ArgumentCaptor<OrderQuery> queryCaptor = ArgumentCaptor.forClass(OrderQuery.class);
        verify(orderDomain).orderAggVO(queryCaptor.capture());
        assertEquals(List.of(99L), queryCaptor.getValue().getOrderIdList());
    }

    @Test
    @DisplayName("查询条件为空返回 null 且不查询")
    void orderAggVO_shouldReturnNullWhenQueryBlank() {
        assertNull(facade().orderAggVO(OrderIdRpcQuery.of(List.of())));

        verify(orderDomain, never()).orderAggVO(any(OrderQuery.class));
    }

    @Test
    @DisplayName("多个订单主键显式拒绝")
    void orderAggVO_shouldRejectMultipleOrderIds() {
        assertThrows(BusinessException.class,
                () -> facade().orderAggVO(OrderIdRpcQuery.of(List.of(99L, 100L))));

        verify(orderDomain, never()).orderAggVO(any(OrderQuery.class));
    }
}
