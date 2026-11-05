package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.freight.FreightDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.req.SkuOrderCommand;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderExt;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 三方关闭订单领域测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("三方关闭订单")
class OrderDomainThirdPartyCloseTest {

    private static final String ORDER_NO = "O202610301804310001";
    private static final Long CHANNEL_ID = 10L;
    private static final Long SUPPLIER_ID = 2L;

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RefundRepository refundRepository;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private SupplierApi supplierApi;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private PayApi balancePayApi;
    @Mock
    private FreightDomain freightDomain;
    @Mock
    private SettleDomain settleDomain;

    @InjectMocks
    private OrderDomainImpl orderDomain;

    @Test
    @DisplayName("待发货/待收货 SKU 分别关闭并收敛订单")
    void closeShouldCloseAllClosableSkusAndOrder() {
        OrderDTO order = order(OrderEnum.State.WAIT_DELIVER);
        SkuOrderDTO waitDeliver = sku("SKU-1", OrderEnum.State.WAIT_DELIVER);
        SkuOrderDTO waitReceive = sku("SKU-2", OrderEnum.State.WAIT_RECEIVE);
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(order);
        when(orderRepository.skuOrderList(any(SkuOrderQuery.class))).thenReturn(page(waitDeliver, waitReceive));
        when(orderRepository.batchUpdateSkuOrderState(anyList(), eq(OrderEnum.State.WAIT_DELIVER),
                eq(OrderEnum.State.CLOSE), any(SkuOrderCommand.class))).thenReturn(1);
        when(orderRepository.batchUpdateSkuOrderState(anyList(), eq(OrderEnum.State.WAIT_RECEIVE),
                eq(OrderEnum.State.CLOSE), any(SkuOrderCommand.class))).thenReturn(1);
        when(orderRepository.batchUpdateOrderState(anyList(), eq(OrderEnum.State.WAIT_DELIVER),
                eq(OrderEnum.State.CLOSE), any(OrderExt.class))).thenReturn(1);

        boolean closed = orderDomain.thirdPartyCloseOrder(ORDER_NO);

        assertTrue(closed);
        verify(orderRepository).batchUpdateSkuOrderState(eq(List.of("SKU-1")), eq(OrderEnum.State.WAIT_DELIVER),
                eq(OrderEnum.State.CLOSE), any(SkuOrderCommand.class));
        verify(orderRepository).batchUpdateSkuOrderState(eq(List.of("SKU-2")), eq(OrderEnum.State.WAIT_RECEIVE),
                eq(OrderEnum.State.CLOSE), any(SkuOrderCommand.class));
        verify(orderRepository).batchUpdateOrderState(eq(List.of(ORDER_NO)), eq(OrderEnum.State.WAIT_DELIVER),
                eq(OrderEnum.State.CLOSE), any(OrderExt.class));
        verify(localMessageApi).publishSkuOrderState("SKU-1", ORDER_NO, "OUT-1", CHANNEL_ID, SUPPLIER_ID,
                OrderEnum.OrderType.MEMBER, OrderEnum.State.WAIT_DELIVER, OrderEnum.State.CLOSE);
        verify(localMessageApi).publishSkuOrderState("SKU-2", ORDER_NO, "OUT-1", CHANNEL_ID, SUPPLIER_ID,
                OrderEnum.OrderType.MEMBER, OrderEnum.State.WAIT_RECEIVE, OrderEnum.State.CLOSE);
        verify(localMessageApi).publishOrderState(OrderEnum.OrderType.MEMBER, CHANNEL_ID, "OUT-1",
                OrderEnum.State.WAIT_DELIVER, OrderEnum.State.CLOSE);
        verify(localMessageApi).sendOrderNewRecordEvent(anyList(), eq(OrderEnum.State.WAIT_DELIVER),
                eq(OrderEnum.State.CLOSE), eq(AccountEnum.Identity.PLATFORM.getCode()),
                eq(AccountEnum.Identity.PLATFORM));
    }

    @Test
    @DisplayName("已关闭订单: 幂等成功, 不重复更新")
    void alreadyClosedShouldReturnTrue() {
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(order(OrderEnum.State.CLOSE));

        boolean closed = orderDomain.thirdPartyCloseOrder(ORDER_NO);

        assertTrue(closed);
        verify(orderRepository, never()).batchUpdateOrderState(anyList(), any(), any(), any());
        verify(orderRepository, never()).batchUpdateSkuOrderState(anyList(), any(),
                eq(OrderEnum.State.CLOSE), any(SkuOrderCommand.class));
    }

    @Test
    @DisplayName("已完成订单: 拒绝关闭")
    void successOrderShouldReturnFalse() {
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(order(OrderEnum.State.SUCCESS));

        boolean closed = orderDomain.thirdPartyCloseOrder(ORDER_NO);

        assertFalse(closed);
        verify(orderRepository, never()).batchUpdateOrderState(anyList(), any(), any(), any());
    }

    @Test
    @DisplayName("存在已完成SKU: 拒绝关闭")
    void successSkuShouldReturnFalse() {
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(order(OrderEnum.State.DOWN_RECEIVE));
        when(orderRepository.skuOrderList(any(SkuOrderQuery.class)))
                .thenReturn(page(sku("SKU-1", OrderEnum.State.SUCCESS), sku("SKU-2", OrderEnum.State.DOWN_RECEIVE)));

        boolean closed = orderDomain.thirdPartyCloseOrder(ORDER_NO);

        assertFalse(closed);
        verify(orderRepository, never()).batchUpdateOrderState(anyList(), any(), any(), any());
    }

    @Test
    @DisplayName("订单不存在: 返回 false")
    void missingOrderShouldReturnFalse() {
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(null);

        assertFalse(orderDomain.thirdPartyCloseOrder(ORDER_NO));
    }

    private OrderDTO order(OrderEnum.State state) {
        OrderDTO order = new OrderDTO();
        order.setId(1L);
        order.setOrderNo(ORDER_NO);
        order.setOrderState(state);
        order.setChannelId(CHANNEL_ID);
        order.setOutOrderNo("OUT-1");
        order.setOrderType(OrderEnum.OrderType.MEMBER);
        order.setMemberId(20L);
        return order;
    }

    private SkuOrderDTO sku(String skuOrderNo, OrderEnum.State state) {
        SkuOrderDTO sku = new SkuOrderDTO();
        sku.setSkuOrderNo(skuOrderNo);
        sku.setSkuId(100L);
        sku.setOrderNo(ORDER_NO);
        sku.setOrderState(state);
        sku.setSupplierId(SUPPLIER_ID);
        return sku;
    }

    private Page<SkuOrderDTO> page(SkuOrderDTO... skus) {
        Page<SkuOrderDTO> page = new Page<>();
        page.setRecords(List.of(skus));
        return page;
    }
}
