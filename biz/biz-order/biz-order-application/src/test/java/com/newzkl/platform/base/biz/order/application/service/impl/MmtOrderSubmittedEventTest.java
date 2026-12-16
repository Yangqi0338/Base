package com.newzkl.platform.base.biz.order.application.service.impl;

import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.model.req.CommitMemberOrderCommand;
import com.newzkl.platform.base.biz.order.model.req.MemberOrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.common.ddd.facade.GoodsVO;
import com.newzkl.platform.base.common.ddd.facade.OrderGoodsCheckReq;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.notNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtOrderSubmittedEventTest {
    @Mock OrderDomain orders;
    @Mock OrderRepository repository;
    @Mock LocalMessageApi messages;
    @Mock GoodsApi goodsApi;
    @Mock OrderService orderService;
    @InjectMocks CommitOrderImpl commit;

    private OrderRes prepare() {
        OrderRes order = new OrderRes();
        order.setId(10L);
        order.setOrderNo("M10");
        order.setStoreId(30L);
        order.setChannelId(20L);
        OrderAmountVO amount = new OrderAmountVO();
        amount.setTotalAmount(Money.of("150"));
        order.setAmount(amount);
        OrderCreateRes pending = new OrderCreateRes();
        pending.setOrderAgg(order);
        when(orders.getPrePayOrder(any())).thenReturn(pending);
        return order;
    }

    @Test
    void publishedOnceOnPersistedSubmission() {
        OrderRes order = prepare();
        verifyNoInteractions(messages);
        commit.commitMemberPrePayOrder(new CommitMemberOrderCommand());
        var sequence = inOrder(orders, messages);
        sequence.verify(orders).orderAggCreate(order);
        sequence.verify(messages).publishOrderCreated(eq(order), notNull());
    }

    @Test
    void failedSubmissionDoesNotPublish() {
        OrderRes order = prepare();
        doThrow(new IllegalStateException()).when(orders).orderAggCreate(order);
        assertThrows(IllegalStateException.class, () -> commit.commitMemberPrePayOrder(new CommitMemberOrderCommand()));
        verifyNoInteractions(messages);
    }

    @Test
    void channelOrderDoesNotPublishMemberOrderCreateEvent() {
        OrderRes order = new OrderRes();
        order.setId(11L);
        order.setOrderNo("C11");
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderNo("C11");
        orderCreateRes.setOrderAgg(order);
        when(goodsApi.orderCheck(any(OrderGoodsCheckReq.class), any(List.class)))
                .thenReturn(PlatformResult.success(new OrderGoodsCheckV2Res()));
        when(orders.createOrder(any(), any())).thenReturn(orderCreateRes);
        OrderCreateCommand command = new OrderCreateCommand();
        command.setOrderType(OrderEnum.OrderType.CHANNEL);
        command.setOrderGoodsList(List.of());
        command.setShipVO(new ShipVO());

        commit.commitOrder(command, new MemberOrderCreateCommand());

        verify(orders).orderAggCreate(order);
        verify(orderService).orderBalancePay("C11");
        verifyNoInteractions(messages);
    }
}
