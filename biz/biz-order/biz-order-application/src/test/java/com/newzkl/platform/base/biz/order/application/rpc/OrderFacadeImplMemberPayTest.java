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
import com.newzkl.platform.base.biz.order.facade.model.order.OrderMemberPayRpcReq;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员支付推进订单测试 (slug96 F3: 订单 CAS 未命中时不得写状态记录并须返回失败)
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员支付成功推进订单")
class OrderFacadeImplMemberPayTest {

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
    @DisplayName("订单已关闭(CAS 命中 0 行): 返回 false, 不写状态记录")
    void closedOrderShouldNotAdvance() {
        when(orderDomain.batchUpdateOrderState(eq(List.of("NO-1")), eq(OrderEnum.State.MEMBER_WAIT_PAY),
                eq(OrderEnum.State.CHANNEL_WAIT_PAY), isNull())).thenReturn(0);

        assertFalse(facade().orderMemberPay(OrderMemberPayRpcReq.of(List.of("NO-1"))));
        verify(localMessageApi, never()).sendOrderNewRecordEvent(anyList(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("订单待付款(CAS 命中 1 行): 返回 true, 写一条 1→2 状态记录")
    void waitPayOrderShouldAdvance() {
        when(orderDomain.batchUpdateOrderState(eq(List.of("NO-2")), eq(OrderEnum.State.MEMBER_WAIT_PAY),
                eq(OrderEnum.State.CHANNEL_WAIT_PAY), isNull())).thenReturn(1);
        when(orderDomain.orderAggVO("NO-2")).thenReturn(new OrderRes());

        assertTrue(facade().orderMemberPay(OrderMemberPayRpcReq.of(List.of("NO-2"))));
        verify(localMessageApi, times(1)).sendOrderNewRecordEvent(anyList(), eq(OrderEnum.State.MEMBER_WAIT_PAY),
                eq(OrderEnum.State.CHANNEL_WAIT_PAY), any(), any());
    }

    @Test
    @DisplayName("空单号列表返回 false")
    void emptyListShouldReturnFalse() {
        assertFalse(facade().orderMemberPay(OrderMemberPayRpcReq.of(Collections.emptyList())));
    }
}
