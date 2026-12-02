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
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.DeliverItemVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 发货创建-供应商结算配置校验测试
 *
 * <p>覆盖快照优先、快照为空回查供应商账期、缺配置拦截落库、外部供应链商品豁免</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("发货创建-供应商结算配置校验")
class OrderDomainDeliverSettlementConfigTest {

    /** 订单ID */
    private static final Long ORDER_ID = 1001L;
    /** 订单号 */
    private static final String ORDER_NO = "O202610240000000001";
    /** SKU_ID */
    private static final Long SKU_ID = 2001L;
    /** 供应商ID */
    private static final Long SUPPLIER_ID = 3001L;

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
    @DisplayName("① 快照为空且供应商未配置: 抛 602 且不落发货单")
    void shouldRejectWhenSnapshotAndSupplierConfigMissing() {
        givenDeliverableOrder();
        givenSkuOrders(skuOrder(SpuEnum.ChannelType.SELECTION, null));
        when(supplierApi.settleOrderType(SUPPLIER_ID)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> orderDomain.deliverCreate(deliverCommand()));

        assertEquals(BaseErrorCode.PARAM.getCode(), ex.getCode(), "缺配置应返回参数异常码");
        assertTrue(ex.getMessage().contains("供应商结算配置异常"), "异常文案需明确结算配置异常: " + ex.getMessage());
        verify(orderRepository, never()).deliverSave(any());
    }

    @Test
    @DisplayName("② 快照为空但供应商已配置: 正常发货")
    void shouldAllowWhenSupplierConfigExists() {
        givenDeliverableOrder();
        givenSkuOrders(skuOrder(SpuEnum.ChannelType.SELECTION, null));
        when(supplierApi.settleOrderType(SUPPLIER_ID)).thenReturn(SettleEnum.Type.RECEIVE);

        orderDomain.deliverCreate(deliverCommand());

        verify(orderRepository).deliverSave(any(Deliver.class));
    }

    @Test
    @DisplayName("③ 快照已有结算方式: 不查供应商配置也放行")
    void shouldAllowWithoutSupplierLookupWhenSnapshotExists() {
        givenDeliverableOrder();
        givenSkuOrders(skuOrder(SpuEnum.ChannelType.SELECTION, SettleEnum.Type.ORDER_SUCCESS));

        orderDomain.deliverCreate(deliverCommand());

        verify(orderRepository).deliverSave(any(Deliver.class));
        verifyNoInteractions(supplierApi);
    }

    @Test
    @DisplayName("④ 外部供应链商品: 配置缺失也放行")
    void shouldAllowOutChannelWithoutSupplierConfig() {
        givenDeliverableOrder();
        givenSkuOrders(skuOrder(SpuEnum.ChannelType.OUT, null));

        orderDomain.deliverCreate(deliverCommand());

        verify(orderRepository).deliverSave(any(Deliver.class));
        verifyNoInteractions(supplierApi);
    }

    @Test
    @DisplayName("⑤ 整单发完且缺供应商: 仍投递微信发货上报, 跳过发货统计")
    void shouldPublishWxUploadWhenFullyDelivered() {
        OrderDTO order = new OrderDTO();
        order.setId(ORDER_ID);
        order.setOrderNo(ORDER_NO);
        order.setOrderState(OrderEnum.State.WAIT_DELIVER);
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(order);
        when(orderRepository.updateSkuDeliverCount(anyString(), any(DeliverItemVO.class))).thenReturn(1);
        when(refundRepository.countRefund(any())).thenReturn(0);
        SkuOrderDTO delivered = skuOrder(SpuEnum.ChannelType.SELECTION, SettleEnum.Type.ORDER_SUCCESS);
        delivered.setOrderState(OrderEnum.State.WAIT_RECEIVE);
        Page<SkuOrderDTO> beforeDeliver = new Page<>();
        beforeDeliver.setRecords(List.of(skuOrder(SpuEnum.ChannelType.SELECTION, SettleEnum.Type.ORDER_SUCCESS)));
        Page<SkuOrderDTO> afterDeliver = new Page<>();
        afterDeliver.setRecords(List.of(delivered));
        when(orderRepository.skuOrderList(any(SkuOrderQuery.class))).thenReturn(beforeDeliver, afterDeliver);
        when(orderRepository.querySkuOrderNoList(eq(ORDER_NO), anyList())).thenReturn(List.of("S" + ORDER_NO));
        when(orderRepository.batchUpdateOrderState(anyList(), eq(OrderEnum.State.WAIT_DELIVER),
                eq(OrderEnum.State.WAIT_RECEIVE), any())).thenReturn(1);
        DeliverCommand command = deliverCommand();
        command.getDeliverItemCommandList().get(0).setCount(2);

        orderDomain.deliverCreate(command);

        verify(localMessageApi).publishWxShippingUpload(ORDER_NO, false);
        verify(localMessageApi, never()).publishOrderDelivered(anyLong(), anyString(), any(), any());
    }

    /**
     * 构造待发货订单
     */
    private void givenDeliverableOrder() {
        OrderDTO order = new OrderDTO();
        order.setId(ORDER_ID);
        order.setOrderNo(ORDER_NO);
        order.setOrderState(OrderEnum.State.WAIT_DELIVER);
        order.setSupplierId(SUPPLIER_ID);
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(order);
        when(orderRepository.updateSkuDeliverCount(anyString(), any(DeliverItemVO.class))).thenReturn(1);
        when(refundRepository.countRefund(any())).thenReturn(0);
    }

    /**
     * 构造发货查询返回的 SKU 列表
     *
     * @param skuOrders SKU 订单
     */
    private void givenSkuOrders(SkuOrderDTO... skuOrders) {
        Page<SkuOrderDTO> page = new Page<>();
        page.setRecords(List.of(skuOrders));
        when(orderRepository.skuOrderList(any(SkuOrderQuery.class))).thenReturn(page);
    }

    /**
     * 构造 SKU 订单
     *
     * @param channelType     渠道类型
     * @param settleOrderType 结算方式快照, 可空
     * @return SKU 订单
     */
    private SkuOrderDTO skuOrder(SpuEnum.ChannelType channelType, SettleEnum.Type settleOrderType) {
        OrderSpuInfo spuInfo = new OrderSpuInfo();
        spuInfo.setChannelType(channelType);
        SkuOrderDTO skuOrder = new SkuOrderDTO();
        skuOrder.setSkuId(SKU_ID);
        skuOrder.setOrderState(OrderEnum.State.WAIT_DELIVER);
        skuOrder.setCount(2);
        skuOrder.setDeliverCount(0);
        skuOrder.setRefundingCount(0);
        skuOrder.setRefundedCount(0);
        skuOrder.setSettleOrderType(settleOrderType);
        skuOrder.setSpuInfo(spuInfo);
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
