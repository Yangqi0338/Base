package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrderItem;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.base.biz.order.model.req.ReverseSettleCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleOrderItemCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleOrderNodeCommand;
import com.newzkl.platform.base.biz.order.model.res.RevokeWaitSettleRes;
import com.newzkl.platform.base.biz.order.model.res.ReverseSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundSettleStateVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SettleDomainImpl} 9402 重构行为测试
 *
 * <p>覆盖: 节点落 settle_order(+item) 与归属日计算 (RECEIVE/ORDER_SUCCESS/COMPLETE_DELAY)、
 * appendSettlement 重构结算单、反向单幂等与次日归属、售后三态、未结算撤销。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("结算领域服务-9402")
class SettleDomainImplTest {

    private static final Long SUPPLIER_ID = 7001L;
    private static final Long ORDER_ID = 8801L;
    private static final Long SKU_ID = 9001L;
    private static final Long SPU_ID = 8001L;
    private static final Long REFUND_ID = 6001L;
    private static final String ORDER_NO = "ORD20261021001";

    @Mock
    private SettleRepository settleRepository;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private OrderRepository orderRepository;

    private SettleDomainImpl settleDomain;

    @BeforeEach
    void setUp() {
        settleDomain = new TestableSettleDomainImpl(settleRepository, localMessageApi, orderRepository);
        when(settleRepository.settleOrderSave(any())).thenReturn(ORDER_ID);
        when(settleRepository.settleOrderItemDeleteBySource(anyLong(), anyInt(), any())).thenReturn(0);
        when(settleRepository.settleOrderItemDeleteBySku(anyLong(), anyLong())).thenReturn(1);
        when(settleRepository.settleOrderListBySupplierDate(any(), any(), any())).thenReturn(Collections.emptyList());
        when(settleRepository.settleOrderListByOrderNo(any())).thenReturn(Collections.emptyList());
    }

    @Test
    @DisplayName("收货节点(RECEIVE): 落 settle_order + 商品明细, 归属日=收货日")
    void receiveNodeShouldCreateOrderAndGoodsItem() {
        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 0, 0L)).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID)).thenReturn(config(EarningsEnum.SettleType.RECEIVE, null));
        LocalDateTime nodeTime = LocalDateTime.of(2026, 10, 21, 10, 30);

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE, nodeTime, goodsItem(3000L, 2)));

        ArgumentCaptor<SettleOrder> orderCaptor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(orderCaptor.capture());
        SettleOrder saved = orderCaptor.getAllValues().get(0);
        assertEquals(LocalDate.of(2026, 10, 21), saved.getSettleDate());
        assertEquals(0, saved.getSettleScene());
        assertEquals(EarningsEnum.SettleType.RECEIVE.getCode(), saved.getSettleType());
        assertEquals(SettleEnum.Node.RECEIVE.getCode(), saved.getTriggerNode());
        ArgumentCaptor<List<SettleOrderItem>> itemCaptor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository).settleOrderItemSaveBatch(itemCaptor.capture());
        SettleOrderItem item = itemCaptor.getValue().get(0);
        assertEquals(0, item.getItemSource());
        assertEquals(3000L, item.getGoodsAmount().getCent());
        assertEquals(3000L, item.getSettleMoney().getCent());
    }

    @Test
    @DisplayName("完成节点(COMPLETE_DELAY): 归属日=完成日+配置N天")
    void completeNodeShouldUseCompleteDelayDay() {
        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 0, 0L)).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID)).thenReturn(config(EarningsEnum.SettleType.COMPLETE_DELAY, 7));
        LocalDateTime nodeTime = LocalDateTime.of(2026, 10, 21, 18, 0);

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.COMPLETE, nodeTime, goodsItem(5000L, 1)));

        ArgumentCaptor<SettleOrder> orderCaptor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(orderCaptor.capture());
        assertEquals(LocalDate.of(2026, 10, 28), orderCaptor.getAllValues().get(0).getSettleDate());
    }

    @Test
    @DisplayName("收货节点但配置为完成即结: 归属日为空 (等完成节点)")
    void receiveNodeWithOrderSuccessShouldWaitComplete() {
        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 0, 0L)).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID)).thenReturn(config(EarningsEnum.SettleType.ORDER_SUCCESS, null));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE, LocalDateTime.now(), goodsItem(3000L, 1)));

        ArgumentCaptor<SettleOrder> orderCaptor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(orderCaptor.capture());
        assertNull(orderCaptor.getAllValues().get(0).getSettleDate());
        // 未到期不 append 结算单
        verify(settleRepository, never()).settleRecordEdit(any());
    }

    @Test
    @DisplayName("appendSettlement: 按归属日重构结算单金额与类型×SPU 明细")
    void appendSettlementShouldRebuildRecord() {
        SettleOrder order = new SettleOrder();
        order.setId(ORDER_ID);
        order.setSupplierId(SUPPLIER_ID);
        order.setOrderNo(ORDER_NO);
        order.setSettleDate(LocalDate.of(2026, 10, 21));
        order.setSettleScene(0);
        order.setGoodsAmount(Money.of(3000L));
        order.setFreightAmount(Money.of(500L));
        order.setRefundAmount(Money.ZERO);
        order.setSettleMoney(Money.of(3500L));
        order.setSkuCount(2);
        when(settleRepository.settleOrderListBySupplierDate(SUPPLIER_ID, order.getSettleDate(), 0))
                .thenReturn(Collections.singletonList(order));
        SettleRecordDTO record = new SettleRecordDTO();
        record.setId(5001L);
        record.setSupplierId(SUPPLIER_ID);
        record.setCode("SETTLE-X");
        record.setRecordType(SettleEnum.RecordType.NORMAL);
        when(settleRepository.settleRecordBySupplierAndDate(SUPPLIER_ID, order.getSettleDate(),
                SettleEnum.RecordType.NORMAL)).thenReturn(record);
        SettleOrderItem goods = new SettleOrderItem();
        goods.setItemSource(0);
        goods.setSpuId(SPU_ID);
        goods.setSkuCount(2);
        goods.setGoodsAmount(Money.of(3000L));
        goods.setFreightAmount(Money.of(500L));
        goods.setSettleMoney(Money.of(3500L));
        when(settleRepository.settleOrderItemList(ORDER_ID)).thenReturn(Collections.singletonList(goods));

        settleDomain.appendSettlement(order);

        ArgumentCaptor<SettleRecordDTO> recordCaptor = ArgumentCaptor.forClass(SettleRecordDTO.class);
        verify(settleRepository).settleRecordEdit(recordCaptor.capture());
        assertEquals(3000L, recordCaptor.getValue().getGoodsAmount().getCent());
        assertEquals(500L, recordCaptor.getValue().getFreightAmount().getCent());
        assertEquals(3500L, recordCaptor.getValue().getSettleMoney().getCent());
        verify(settleRepository).settleRecordItemDeleteByRecordId(5001L);
        ArgumentCaptor<List<com.newzkl.platform.base.biz.order.model.dto.SettleRecordItemDTO>> itemCaptor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository).settleRecordItemSaveBatch(itemCaptor.capture());
        assertEquals(1, itemCaptor.getValue().size());
        assertEquals(0, itemCaptor.getValue().get(0).getSettleSource());
    }

    @Test
    @DisplayName("反向结算: 幂等命中不重复落库; 新建归属日=次日且场景=1")
    void reverseSettleShouldBeIdempotentAndNextDay() {
        SettleOrder exist = new SettleOrder();
        exist.setId(9001L);
        exist.setSettleDate(LocalDate.now().plusDays(1));
        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 1, REFUND_ID)).thenReturn(exist);

        ReverseSettleRes existed = settleDomain.createReverseSettle(reverseCommand(Money.of(500L)));
        assertTrue(existed.isExisted());
        verify(settleRepository, never()).settleOrderSave(any());

        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 1, REFUND_ID)).thenReturn(null);
        ReverseSettleRes created = settleDomain.createReverseSettle(reverseCommand(Money.of(500L)));
        assertEquals(false, created.isExisted());
        ArgumentCaptor<SettleOrder> captor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(captor.capture());
        SettleOrder saved = captor.getAllValues().get(0);
        assertEquals(1, saved.getSettleScene());
        assertEquals(REFUND_ID, saved.getReverseRef());
        assertEquals(LocalDate.now().plusDays(1), saved.getSettleDate());
        ArgumentCaptor<List<SettleOrderItem>> itemCaptor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository).settleOrderItemSaveBatch(itemCaptor.capture());
        assertEquals(2, itemCaptor.getValue().get(0).getItemSource());
        assertEquals(-500L, itemCaptor.getValue().get(0).getSettleMoney().getCent());
    }

    @Test
    @DisplayName("售后退款三态: 已结算返回 SETTLED+原单ID; 待结算返回 WAIT_SETTLE")
    void queryRefundSettleStateShouldReturnThreeStates() {
        SettleOrder settled = new SettleOrder();
        settled.setId(ORDER_ID);
        settled.setSettleScene(0);
        settled.setSettleState(1);
        settled.setSettleRecordId(5001L);
        when(settleRepository.settleOrderListByOrderNo(ORDER_NO)).thenReturn(List.of(settled));
        RefundSettleStateVO state = settleDomain.queryRefundSettleState(ORDER_NO, SKU_ID);
        assertEquals(SettleEnum.State.SETTLED, state.getState());
        assertEquals(5001L, state.getSettleRecordId());

        SettleOrder pending = new SettleOrder();
        pending.setId(ORDER_ID);
        pending.setSettleScene(0);
        pending.setSettleState(0);
        when(settleRepository.settleOrderListByOrderNo(ORDER_NO)).thenReturn(List.of(pending));
        SettleOrderItem item = new SettleOrderItem();
        item.setItemSource(0);
        item.setSkuId(SKU_ID);
        when(settleRepository.settleOrderItemList(ORDER_ID)).thenReturn(List.of(item));
        RefundSettleStateVO waitState = settleDomain.queryRefundSettleState(ORDER_NO, SKU_ID);
        assertEquals(SettleEnum.State.WAIT_SETTLE, waitState.getState());
        assertTrue(waitState.isRevocable());
    }

    @Test
    @DisplayName("未结算撤销: 删该SKU明细, 明细为空则整单撤销")
    void revokeWaitSettleShouldRevokeSkuAndOrder() {
        SettleOrder pending = new SettleOrder();
        pending.setId(ORDER_ID);
        pending.setSupplierId(SUPPLIER_ID);
        pending.setOrderNo(ORDER_NO);
        pending.setSettleScene(0);
        pending.setSettleState(0);
        pending.setSettleDate(LocalDate.of(2026, 10, 21));
        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 0, 0L)).thenReturn(pending);
        when(settleRepository.settleOrderItemList(ORDER_ID)).thenReturn(new ArrayList<>());

        RevokeWaitSettleRes res = settleDomain.revokeWaitSettle(ORDER_NO, SKU_ID);

        assertEquals(1, res.getRevokedCount());
        ArgumentCaptor<SettleOrder> captor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(captor.capture());
        assertEquals(2, captor.getValue().getSettleState());
    }

    @Test
    @DisplayName("建行快照: 正向节点按交易单号回填订单主键与下单时间")
    void forwardNodeShouldFillOrderSnapshot() {
        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 0, 0L)).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID)).thenReturn(config(EarningsEnum.SettleType.RECEIVE, null));
        LocalDateTime orderCreateTime = LocalDateTime.of(2026, 10, 20, 8, 0);
        OrderDTO order = new OrderDTO();
        order.setId(ORDER_ID);
        order.setCreateTime(orderCreateTime);
        when(orderRepository.order(any())).thenReturn(order);

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(3000L, 1)));

        ArgumentCaptor<SettleOrder> captor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(captor.capture());
        SettleOrder saved = captor.getAllValues().get(0);
        assertEquals(ORDER_ID, saved.getOrderId());
        assertEquals(orderCreateTime, saved.getCreateOrderTime());
    }

    @Test
    @DisplayName("快照幂等: 存量行已有快照时不再回查 order")
    void existingSnapshotShouldSkipOrderQuery() {
        SettleOrder exist = new SettleOrder();
        exist.setId(ORDER_ID);
        exist.setOrderId(8888L);
        exist.setCreateOrderTime(LocalDateTime.of(2026, 10, 1, 9, 0));
        exist.setSettleType(EarningsEnum.SettleType.RECEIVE.getCode());
        exist.setSettleState(0);
        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 0, 0L)).thenReturn(exist);

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(3000L, 1)));

        verify(orderRepository, never()).order(any());
    }

    @Test
    @DisplayName("快照缺失: order 查不到时不阻断建行, 两列为空")
    void missingOrderShouldNotBlockSave() {
        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 0, 0L)).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID)).thenReturn(config(EarningsEnum.SettleType.RECEIVE, null));
        when(orderRepository.order(any())).thenReturn(null);

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(3000L, 1)));

        ArgumentCaptor<SettleOrder> captor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(captor.capture());
        assertNull(captor.getAllValues().get(0).getOrderId());
        assertNull(captor.getAllValues().get(0).getCreateOrderTime());
    }

    @Test
    @DisplayName("反向建行: 同样回填订单快照")
    void reverseSettleShouldFillOrderSnapshot() {
        when(settleRepository.settleOrderByOrderScene(ORDER_NO, 1, REFUND_ID)).thenReturn(null);
        OrderDTO order = new OrderDTO();
        order.setId(ORDER_ID);
        order.setCreateTime(LocalDateTime.of(2026, 10, 20, 8, 0));
        when(orderRepository.order(any())).thenReturn(order);

        settleDomain.createReverseSettle(reverseCommand(Money.of(500L)));

        ArgumentCaptor<SettleOrder> captor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(captor.capture());
        SettleOrder saved = captor.getAllValues().get(0);
        assertEquals(ORDER_ID, saved.getOrderId());
        assertNotNull(saved.getCreateOrderTime());
    }

    /**
     * 结算配置构造
     *
     * @param settleType 结算类型
     * @param delayDay   完成后N天
     * @return 配置
     */
    private SettlementConfigVO config(EarningsEnum.SettleType settleType, Integer delayDay) {
        SettlementConfigVO config = new SettlementConfigVO();
        config.setOrderType(settleType);
        config.setOrderTypeDay(delayDay);
        return config;
    }

    /**
     * 节点入参构造
     *
     * @param node     节点
     * @param nodeTime 节点时间
     * @param item     明细
     * @return 节点入参
     */
    private SettleOrderNodeCommand nodeCommand(SettleEnum.Node node, LocalDateTime nodeTime, SettleOrderItemCommand item) {
        SettleOrderNodeCommand command = new SettleOrderNodeCommand();
        command.setOrderNo(ORDER_NO);
        command.setSupplierId(SUPPLIER_ID);
        command.setNode(node);
        command.setNodeTime(nodeTime);
        command.setItems(Collections.singletonList(item));
        return command;
    }

    /**
     * 商品明细构造
     *
     * @param goodsAmount 货款
     * @param skuCount    件数
     * @return 明细
     */
    private SettleOrderItemCommand goodsItem(long goodsAmount, int skuCount) {
        SettleOrderItemCommand item = new SettleOrderItemCommand();
        item.setSkuOrderId(ORDER_ID);
        item.setSpuId(SPU_ID);
        item.setSkuId(SKU_ID);
        item.setItemSource(0);
        item.setSkuCount(skuCount);
        item.setGoodsAmount(Money.of(goodsAmount));
        item.setSettleMoney(Money.of(goodsAmount));
        return item;
    }

    /**
     * 反向结算入参构造
     *
     * @param reverseAmount 冲正金额
     * @return 入参
     */
    private ReverseSettleCommand reverseCommand(Money reverseAmount) {
        ReverseSettleCommand command = new ReverseSettleCommand();
        command.setOrderNo(ORDER_NO);
        command.setSupplierId(SUPPLIER_ID);
        command.setSpuId(SPU_ID);
        command.setSkuId(SKU_ID);
        command.setSkuCount(1);
        command.setRefundId(REFUND_ID);
        command.setReverseAmount(reverseAmount);
        return command;
    }

    /**
     * 可测子类: 固定结算单号
     */
    private static class TestableSettleDomainImpl extends SettleDomainImpl {

        /**
         * 单号序号
         */
        private int seq;

        TestableSettleDomainImpl(SettleRepository settleRepository, LocalMessageApi localMessageApi,
                                 OrderRepository orderRepository) {
            super(settleRepository, localMessageApi, orderRepository);
        }

        @Override
        protected String generateSettleRecordCode() {
            return "SETTLE-TEST-" + (++seq);
        }
    }
}
