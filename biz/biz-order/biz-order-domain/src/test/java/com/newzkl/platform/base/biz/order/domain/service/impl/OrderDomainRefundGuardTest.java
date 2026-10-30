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
import com.newzkl.platform.base.biz.order.model.dto.Deliver;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.req.DeliverCommand;
import com.newzkl.platform.base.biz.order.model.req.DeliverItemCommand;
import com.newzkl.platform.base.biz.order.model.req.SkuOrderCommand;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.vo.DeliverItemVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.biz.order.model.vo.RefundItemVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.constant.DeliverErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单履约-售后中拦截测试
 *
 * <p>覆盖发货与确认收货在存在售后中记录时拒绝, 无售后中记录时放行</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("订单履约-售后中拦截")
class OrderDomainRefundGuardTest {

    /** 订单ID */
    private static final Long ORDER_ID = 1001L;
    /** 订单号 */
    private static final String ORDER_NO = "O202610290000000001";
    /** SKU_ID */
    private static final Long SKU_ID = 2001L;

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
    @DisplayName("① 订单存在售后中记录: 拒绝发货且不落发货单")
    void shouldRejectDeliverWhenRefunding() {
        givenOrder(OrderEnum.State.WAIT_DELIVER);
        when(refundRepository.countRefund(any(RefundQuery.class))).thenReturn(1);

        BusinessException ex = assertThrows(BusinessException.class, () -> orderDomain.deliverCreate(deliverCommand()));

        assertEquals(DeliverErrorCode.ORDER_REFUNDING.getCode(), ex.getCode(), "应返回发货售后中错误码");
        verify(orderRepository, never()).deliverSave(any());
    }

    @Test
    @DisplayName("② 订单无售后中记录: 正常发货")
    void shouldAllowDeliverWhenNoRefunding() {
        givenOrder(OrderEnum.State.WAIT_DELIVER);
        when(refundRepository.countRefund(any(RefundQuery.class))).thenReturn(0);
        givenSkuOrders(skuOrder(OrderEnum.State.WAIT_DELIVER, SpuEnum.ChannelType.OUT));
        when(orderRepository.updateSkuDeliverCount(anyString(), any(DeliverItemVO.class))).thenReturn(1);

        orderDomain.deliverCreate(deliverCommand());

        verify(orderRepository).deliverSave(any(Deliver.class));
    }

    @Test
    @DisplayName("③ 订单存在售后中记录: 拒绝确认收货且不改 SKU 状态")
    void shouldRejectReceiveWhenRefunding() {
        givenOrder(OrderEnum.State.WAIT_RECEIVE);
        when(refundRepository.countRefund(any(RefundQuery.class))).thenReturn(1);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderDomain.receiveSkuOrder(ORDER_NO, null));

        assertEquals(OrderErrorCode.RECEIVE_REFUNDING.getCode(), ex.getCode(), "应返回收货售后中错误码");
        verify(orderRepository, never()).batchUpdateSkuOrderState(anyList(), any(), any(), any(SkuOrderCommand.class));
    }

    @Test
    @DisplayName("④ 订单无售后中记录: 正常确认收货")
    void shouldAllowReceiveWhenNoRefunding() {
        givenOrder(OrderEnum.State.WAIT_RECEIVE);
        when(refundRepository.countRefund(any(RefundQuery.class))).thenReturn(0);
        givenSkuOrders(skuOrder(OrderEnum.State.WAIT_RECEIVE, null));
        when(orderRepository.batchUpdateSkuOrderState(anyList(), eq(OrderEnum.State.WAIT_RECEIVE),
                eq(OrderEnum.State.DOWN_RECEIVE), any(SkuOrderCommand.class))).thenReturn(1);

        assertNotNull(orderDomain.receiveSkuOrder(ORDER_NO, null));

        verify(orderRepository).batchUpdateSkuOrderState(anyList(), eq(OrderEnum.State.WAIT_RECEIVE),
                eq(OrderEnum.State.DOWN_RECEIVE), any(SkuOrderCommand.class));
    }

    @Test
    @DisplayName("⑤ 售后完成: 全退 SKU 收敛后主单置 CLOSE")
    void shouldCloseOrderWhenRefundCompleted() {
        givenOrder(OrderEnum.State.WAIT_DELIVER);
        SkuOrderDTO skuOrder = skuOrder(OrderEnum.State.WAIT_DELIVER, null);
        givenSkuOrders(skuOrder);
        when(orderRepository.skuOrderEditForRefundPass(anyString(), anyInt())).thenReturn(1);
        when(orderRepository.batchUpdateOrderState(anyList(), any(), any(), any())).thenReturn(1);
        RefundItemVO refundItem = new RefundItemVO();
        refundItem.setSkuOrderNo(skuOrder.getSkuOrderNo());
        refundItem.setSkuId(SKU_ID);
        refundItem.setCount(2);

        orderDomain.orderRefundUpdateState(ORDER_NO, List.of(refundItem));

        verify(orderRepository).batchUpdateOrderState(anyList(), eq(OrderEnum.State.WAIT_DELIVER),
                eq(OrderEnum.State.CLOSE), any());
    }

    /**
     * 构造指定状态订单
     *
     * @param state 订单状态
     */
    private void givenOrder(OrderEnum.State state) {
        OrderDTO order = new OrderDTO();
        order.setId(ORDER_ID);
        order.setOrderNo(ORDER_NO);
        order.setOrderState(state);
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(order);
    }

    /**
     * 构造 SKU 查询返回
     *
     * @param skuOrders SKU 订单
     */
    private void givenSkuOrders(SkuOrderDTO... skuOrders) {
        Page<SkuOrderDTO> page = new Page<>();
        page.setRecords(List.of(skuOrders));
        when(orderRepository.skuOrderList(any())).thenReturn(page);
    }

    /**
     * 构造 SKU 订单
     *
     * @param state        SKU 状态
     * @param channelType  渠道类型, 可空
     * @return SKU 订单
     */
    private SkuOrderDTO skuOrder(OrderEnum.State state, SpuEnum.ChannelType channelType) {
        SkuOrderDTO skuOrder = new SkuOrderDTO();
        skuOrder.setSkuId(SKU_ID);
        skuOrder.setSkuOrderNo("SKUO202610290000000001");
        skuOrder.setOrderState(state);
        skuOrder.setCount(2);
        skuOrder.setDeliverCount(0);
        skuOrder.setRefundingCount(0);
        skuOrder.setRefundedCount(0);
        if (channelType != null) {
            OrderSpuInfo spuInfo = new OrderSpuInfo();
            spuInfo.setChannelType(channelType);
            skuOrder.setSpuInfo(spuInfo);
        }
        return skuOrder;
    }

    /**
     * 构造拆单发货入参
     *
     * @return 发货命令
     */
    private DeliverCommand deliverCommand() {
        DeliverItemCommand item = new DeliverItemCommand();
        item.setSkuId(SKU_ID);
        item.setCount(1);
        DeliverCommand command = new DeliverCommand();
        command.setOrderNo(ORDER_NO);
        command.setExpressCompanyName("圆通速递");
        command.setExpressNo("YT1234567890");
        command.setDeliverItemCommandList(List.of(item));
        return command;
    }
}
