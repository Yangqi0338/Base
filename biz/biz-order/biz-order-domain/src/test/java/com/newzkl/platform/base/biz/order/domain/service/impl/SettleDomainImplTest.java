package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.config.SettleCycleProperties;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrderItem;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.req.ReverseSettleCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleOrderItemCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleOrderNodeCommand;
import com.newzkl.platform.base.biz.order.model.res.ReverseSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundSettleStateVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SettleDomainImpl} 行为测试 (102: 订单×SPU×供应商 粒度 + 账单周期结算日)
 *
 * <p>覆盖: 分组拆行、到期日与结算日两级推算 (MONTH_ONLY / GOODS_AUDIT)、结算日幂等不重算、
 * appendSettlement 重构结算单、反向单归属、售后状态判定、建行快照回填。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("结算领域服务-102 粒度与账期")
class SettleDomainImplTest {

    private static final Long SUPPLIER_ID = 7001L;
    private static final Long ORDER_ID = 8801L;
    private static final Long SKU_ID = 9001L;
    private static final Long SPU_ID = 8001L;
    private static final Long SPU_ID_2 = 8002L;
    private static final Long REFUND_ID = 6001L;
    private static final String ORDER_NO = "ORD20261021001";

    @Mock
    private SettleRepository settleRepository;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private SettleCycleProperties settleCycleProperties;

    private SettleDomainImpl settleDomain;

    @BeforeEach
    void setUp() {
        settleDomain = new TestableSettleDomainImpl(settleRepository, localMessageApi, orderRepository, goodsApi,
                settleCycleProperties);
        // Mockito 对 Duration 默认回 Duration.ZERO (非 null), 显式置 null 表示未配置覆盖时长
        when(settleCycleProperties.overrideDuration()).thenReturn(null);
        when(settleRepository.settleOrderSave(any())).thenReturn(ORDER_ID);
        when(settleRepository.settleOrderItemDeleteBySource(anyLong(), any(), any(), any())).thenReturn(0);
        when(settleRepository.settleOrderItemDeleteBySku(anyLong(), anyLong())).thenReturn(1);
        when(settleRepository.settleOrderListBySupplierDate(any(), any(), any())).thenReturn(Collections.emptyList());
        when(settleRepository.settleOrderListByOrderNo(any())).thenReturn(Collections.emptyList());
        when(settleRepository.settleOrderItemList(anyLong())).thenReturn(Collections.emptyList());
    }

    // ==================== 分组拆行 ====================

    @Test
    @DisplayName("同订单两个 SPU: 按 (供应商,SPU) 拆两行, 各自定位并各落一批明细")
    void twoSpusShouldCreateTwoRows() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "21"));

        SettleOrderNodeCommand command = baseCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30));
        command.setItems(List.of(goodsItem(SPU_ID, 3000L, 2), goodsItem(SPU_ID_2, 1500L, 1)));

        settleDomain.saveSettleOrderOnNode(command);

        verify(settleRepository).settleOrderBySupplierSpu(ORDER_NO, SUPPLIER_ID, SPU_ID, SettleEnum.Scene.FORWARD, 0L);
        verify(settleRepository).settleOrderBySupplierSpu(ORDER_NO, SUPPLIER_ID, SPU_ID_2, SettleEnum.Scene.FORWARD, 0L);
        ArgumentCaptor<List<SettleOrderItem>> itemCaptor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository, times(2)).settleOrderItemSaveBatch(itemCaptor.capture());
        List<Long> spuIds = itemCaptor.getAllValues().stream()
                .map(batch -> batch.get(0).getSpuId()).toList();
        assertTrue(spuIds.contains(SPU_ID) && spuIds.contains(SPU_ID_2), "两 SPU 应各成一批明细");
    }

    @Test
    @DisplayName("无明细节点 (下单/支付): 不建容器")
    void nodeWithoutItemsShouldNotCreateRow() {
        SettleOrderNodeCommand command = baseCommand(SettleEnum.Node.CREATE, LocalDateTime.now());
        command.setItems(null);

        settleDomain.saveSettleOrderOnNode(command);

        verify(settleRepository, never()).settleOrderSave(any());
        verify(settleRepository, never()).settleOrderBySupplierSpu(any(), any(), any(), any(), any());
    }

    // ==================== 结算日推算 ====================

    @Test
    @DisplayName("收货节点: 到期日=收货日, 该日恰为每月结算日时结算日=到期日")
    void receiveNodeShouldSettleOnDueDateWhenItIsBillDay() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "21"));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 2)));

        SettleOrder saved = firstSaved();
        assertEquals(LocalDate.of(2026, 10, 21), saved.getSettleDate());
        assertEquals(0, saved.getSettleScene());
        assertEquals(EarningsEnum.SettleType.RECEIVE.getCode(), saved.getSettleType());
        assertEquals(SettleEnum.Node.RECEIVE.getCode(), saved.getTriggerNode());
        assertEquals(CommonEnum.YesOrNo.NO, saved.getSettled());
        ArgumentCaptor<List<SettleOrderItem>> itemCaptor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository).settleOrderItemSaveBatch(itemCaptor.capture());
        SettleOrderItem item = itemCaptor.getValue().get(0);
        assertEquals(0, item.getItemSource());
        assertEquals(3000L, item.getGoodsAmount().getCent());
        assertEquals(3000L, item.getSettleMoney().getCent());
    }

    @Test
    @DisplayName("MONTH_ONLY 顺延: 到期日晚于本月结算日时归入下月结算日")
    void monthlyShouldRollToNextBillDay() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "1"));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        assertEquals(LocalDate.of(2026, 11, 1), firstSaved().getSettleDate());
    }

    @Test
    @DisplayName("MONTH_ONLY 配置缺失: 回退每月 1 日, 不抛异常")
    void monthlyMissingConfigShouldFallBackToFirstDay() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, null));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        assertEquals(LocalDate.of(2026, 11, 1), firstSaved().getSettleDate());
    }

    @Test
    @DisplayName("MONTH_ONLY 脏配置: 非数字回退每月 1 日")
    void monthlyNonNumericShouldFallBack() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "abc"));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        assertEquals(LocalDate.of(2026, 11, 1), firstSaved().getSettleDate());
    }

    @Test
    @DisplayName("GOODS_AUDIT: 以审核通过日为起点每 N 天, 取不早于到期日的首个结算日")
    void goodsAuditShouldProrateFromAuditTime() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        SettlementConfigVO config = new SettlementConfigVO();
        config.setOrderType(EarningsEnum.SettleType.RECEIVE);
        config.setDataType(EarningsEnum.DataType.GOODS_AUDIT);
        config.setDataTow("7");
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID)).thenReturn(config);
        // 审核通过 10-01, 到期 10-21 → 相隔 20 天, ceil(20/7)=3 个周期 → 10-01 + 21 天 = 10-22
        stubSpuAuditPassTime(LocalDateTime.of(2026, 10, 1, 9, 0));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        assertEquals(LocalDate.of(2026, 10, 22), firstSaved().getSettleDate());
    }

    @Test
    @DisplayName("GOODS_AUDIT 但 SPU 无审核时间: 回退 MONTH_ONLY")
    void goodsAuditWithoutAuditTimeShouldFallBackToMonthly() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        SettlementConfigVO config = new SettlementConfigVO();
        config.setOrderType(EarningsEnum.SettleType.RECEIVE);
        config.setDataType(EarningsEnum.DataType.GOODS_AUDIT);
        config.setDataTow("7");
        config.setDataOne("1");
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID)).thenReturn(config);
        stubSpuAuditPassTime(null);

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        assertEquals(LocalDate.of(2026, 11, 1), firstSaved().getSettleDate());
    }

    @Test
    @DisplayName("结算日幂等: 存量行已定结算日时节点重放不重算")
    void existingSettleDateShouldNotBeRecalculated() {
        SettleOrder exist = pendingRow();
        exist.setSettleDate(LocalDate.of(2026, 9, 5));
        when(settleRepository.settleOrderBySupplierSpu(ORDER_NO, SUPPLIER_ID, SPU_ID, SettleEnum.Scene.FORWARD, 0L)).thenReturn(exist);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "21"));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        // 已定结算日必须保持, 否则会把行从一张结算单挪到另一张
        assertEquals(LocalDate.of(2026, 9, 5), firstSaved().getSettleDate());
    }

    @Test
    @DisplayName("收货节点但配置为完成即结: 结算日为空 (等完成节点)")
    void receiveNodeWithOrderSuccessShouldWaitComplete() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.ORDER_SUCCESS, null, "21"));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        assertNull(firstSaved().getSettleDate());
        verify(settleRepository, never()).settleRecordEdit(any());
    }

    @Test
    @DisplayName("完成节点(COMPLETE_DELAY): 到期日=完成日+N 天")
    void completeNodeShouldUseCompleteDelayDay() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.COMPLETE_DELAY, 7, "28"));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.COMPLETE,
                LocalDateTime.of(2026, 10, 21, 18, 0), goodsItem(SPU_ID, 5000L, 1)));

        assertEquals(LocalDate.of(2026, 10, 28), firstSaved().getSettleDate());
    }

    // ==================== 测试环境账期覆盖 (h/m/d 时长) ====================

    @Test
    @DisplayName("覆盖 2h: 忽略供应商账期, 计划结算时刻=到期时刻+2 小时, 结算日仍为当天")
    void overrideTwoHoursShouldKeepDueDateAndCarryTime() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        // 真实账期是「每月 1 日」→ 未被覆盖时会推到 11-01
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "1"));
        when(settleCycleProperties.overrideDuration()).thenReturn(Duration.ofHours(2));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        SettleOrder saved = firstSaved();
        assertEquals(LocalDate.of(2026, 10, 21), saved.getSettleDate());
        assertEquals(LocalDateTime.of(2026, 10, 21, 12, 30), saved.getPlanSettleTime());
        // 结算单头落计划结算时刻 (含时分秒), 供 job 到点门禁与出参展示
        ArgumentCaptor<SettleRecordDTO> recordCaptor = ArgumentCaptor.forClass(SettleRecordDTO.class);
        verify(settleRepository).settleRecordSave(recordCaptor.capture());
        assertEquals(LocalDateTime.of(2026, 10, 21, 12, 30), recordCaptor.getValue().getSettleTime());
    }

    @Test
    @DisplayName("覆盖 1d: 计划结算时刻=到期时刻+1 天")
    void overrideOneDayShouldShiftByOneDay() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "1"));
        when(settleCycleProperties.overrideDuration()).thenReturn(Duration.ofDays(1));

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        assertEquals(LocalDate.of(2026, 10, 22), firstSaved().getSettleDate());
    }

    @Test
    @DisplayName("未配覆盖时长: 不生效, 仍走真实账期")
    void noOverrideShouldFallBackToRealCycle() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "1"));
        // 未打桩 → 属性解析出 null, 等价于未配置
        when(settleCycleProperties.overrideDuration()).thenReturn(null);

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        assertEquals(LocalDate.of(2026, 11, 1), firstSaved().getSettleDate());
    }

    // ==================== 结算单归档 ====================

    @Test
    @DisplayName("appendSettlement: 按结算日重构结算单金额与类型×SPU 明细")
    void appendSettlementShouldRebuildRecord() {
        SettleOrder order = pendingRow();
        order.setSettleDate(LocalDate.of(2026, 10, 21));
        order.setGoodsAmount(Money.of(3000L));
        order.setFreightAmount(Money.of(500L));
        order.setRefundAmount(Money.ZERO);
        order.setSettleMoney(Money.of(3500L));
        order.setSkuCount(2);
        when(settleRepository.settleOrderListBySupplierDate(SUPPLIER_ID, order.getSettleDate(), SettleEnum.Scene.FORWARD))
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
        ArgumentCaptor<List<com.newzkl.platform.base.biz.order.model.dto.SettleRecordItemDTO>> itemCaptor =
                ArgumentCaptor.forClass(List.class);
        verify(settleRepository).settleRecordItemSaveBatch(itemCaptor.capture());
        assertEquals(1, itemCaptor.getValue().size());
        assertEquals(0, itemCaptor.getValue().get(0).getSettleSource());
    }

    // ==================== 售后冲正: 分流 ====================

    @Test
    @DisplayName("未结算分流: 不建反向单, 在正向行加售后冲正项, 冲正额含折算运费")
    void unsettledShouldAppendReverseItemOnForward() {
        SettleOrder forward = pendingRow();
        forward.setSettleDate(LocalDate.of(2026, 11, 1));
        stubForward(forward);
        // 正向该 SKU: 5 件、运费 1000 分; 售后退 2 件 → 折算运费 400
        stubForwardSkuItem(5000L, 1000L, 5);

        settleDomain.createReverseSettle(reverseCommand(Money.of(500L), 2));

        ArgumentCaptor<SettleOrder> orderCaptor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(orderCaptor.capture());
        assertTrue(orderCaptor.getAllValues().stream().allMatch(o -> o.getSettleScene() == 0),
                "未结算分支不得建反向行");

        ArgumentCaptor<List<SettleOrderItem>> itemCaptor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository).settleOrderItemSaveBatch(itemCaptor.capture());
        SettleOrderItem item = itemCaptor.getValue().get(0);
        assertEquals(2, item.getItemSource());
        assertEquals(900L, item.getRefundAmount().getCent(), "冲正额 = 货款 500 + 折算运费 400");
        assertEquals(-900L, item.getSettleMoney().getCent());
        assertEquals(REFUND_ID, item.getRefundId());
    }

    @Test
    @DisplayName("已结算分流: 建反向单, 货款与运费各一行负额, refundAmount 恒为 0")
    void settledShouldCreateReverseOrderWithNegativeRows() {
        stubForward(settledRow());
        stubForwardSkuItem(5000L, 1000L, 5);
        stubNextDayAsBillDay();

        settleDomain.createReverseSettle(reverseCommand(Money.of(500L), 2));

        SettleOrder reverse = firstSaved();
        assertEquals(1, reverse.getSettleScene());
        assertEquals(REFUND_ID, reverse.getReverseRef());
        assertEquals(SPU_ID, reverse.getSpuId());
        assertEquals(LocalDate.now().plusDays(1), reverse.getSettleDate());
        assertEquals(CommonEnum.YesOrNo.NO, reverse.getSettled());

        // replaceOrderItems 按明细来源分批存, 且分组顺序不定 → 合并批次后按来源断言
        List<SettleOrderItem> items = capturedSavedItems(2);
        assertEquals(2, items.size(), "货款与运费各一行");
        SettleOrderItem goodsItem = items.stream()
                .filter(i -> Integer.valueOf(0).equals(i.getItemSource())).findFirst().orElseThrow();
        SettleOrderItem freightItem = items.stream()
                .filter(i -> Integer.valueOf(1).equals(i.getItemSource())).findFirst().orElseThrow();
        assertEquals(-500L, goodsItem.getGoodsAmount().getCent());
        assertEquals(-500L, goodsItem.getSettleMoney().getCent());
        assertEquals(0L, goodsItem.getRefundAmount().getCent(), "冲正已体现在负的货款上, 不得再记 refund");
        assertEquals(-400L, freightItem.getFreightAmount().getCent());
        assertEquals(-400L, freightItem.getSettleMoney().getCent());
    }

    @Test
    @DisplayName("已结算分流: 正向无运费时反向单只出货款一行")
    void settledWithoutFreightShouldCreateGoodsRowOnly() {
        stubForward(settledRow());
        stubForwardSkuItem(5000L, 0L, 5);
        stubNextDayAsBillDay();

        settleDomain.createReverseSettle(reverseCommand(Money.of(500L), 2));

        ArgumentCaptor<List<SettleOrderItem>> itemCaptor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository).settleOrderItemSaveBatch(itemCaptor.capture());
        assertEquals(1, itemCaptor.getValue().size());
        assertEquals(0, itemCaptor.getValue().get(0).getItemSource());
    }

    @Test
    @DisplayName("全额退: 折算运费取全额, 不因整除丢分")
    void fullRefundShouldTakeWholeFreight() {
        stubForward(settledRow());
        stubForwardSkuItem(5000L, 1000L, 5);
        stubNextDayAsBillDay();

        settleDomain.createReverseSettle(reverseCommand(Money.of(5000L), 5));

        List<SettleOrderItem> items = capturedSavedItems(2);
        SettleOrderItem freightItem = items.stream()
                .filter(i -> Integer.valueOf(1).equals(i.getItemSource())).findFirst().orElseThrow();
        assertEquals(-1000L, freightItem.getFreightAmount().getCent());
    }

    @Test
    @DisplayName("无正向行: 无账可冲, 不落任何库")
    void noForwardShouldDoNothing() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);

        ReverseSettleRes res = settleDomain.createReverseSettle(reverseCommand(Money.of(500L), 1));

        assertEquals(false, res.isExisted());
        verify(settleRepository, never()).settleOrderSave(any());
        verify(settleRepository, never()).settleOrderItemSaveBatch(any());
    }

    @Test
    @DisplayName("跨路径幂等: 正向行已有该 (售后单,SKU) 冲正项时, 原单已结算也不得再建反向单")
    void alreadyReversedOnForwardShouldNotCreateReverseAgain() {
        SettleOrder forward = settledRow();
        stubForward(forward);
        // 该冲正项是先前"原单未结算"时落下的
        when(settleRepository.settleOrderItemList(ORDER_ID)).thenReturn(List.of(refundDetail(SKU_ID)));

        ReverseSettleRes res = settleDomain.createReverseSettle(reverseCommand(Money.of(500L), 1));

        assertTrue(res.isExisted());
        assertEquals(ORDER_ID, res.getReverseWaitSettleId());
        verify(settleRepository, never()).settleOrderSave(any());
        verify(settleRepository, never()).settleOrderItemSaveBatch(any());
    }

    @Test
    @DisplayName("同售后单第二 SKU: 反向行已存在但不含该 SKU 时复用该行追加")
    void secondSkuOfSameRefundShouldReuseReverseRow() {
        stubForward(settledRow());
        SettleOrder existReverse = new SettleOrder();
        existReverse.setId(9001L);
        existReverse.setSettleScene(1);
        existReverse.setSettleDate(LocalDate.now().plusDays(1));
        when(settleRepository.settleOrderBySupplierSpu(ORDER_NO, SUPPLIER_ID, SPU_ID, SettleEnum.Scene.REVERSE, REFUND_ID))
                .thenReturn(existReverse);
        // 反向行里只有别的 SKU 的冲正明细 → 本 SKU 尚未冲正
        when(settleRepository.settleOrderItemList(9001L)).thenReturn(List.of(refundDetail(SKU_ID + 1)));
        stubForwardSkuItem(5000L, 0L, 5);

        settleDomain.createReverseSettle(reverseCommand(Money.of(500L), 1));

        // 复用已有反向行: 不新建, 但仍替换明细
        ArgumentCaptor<SettleOrder> captor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(captor.capture());
        assertTrue(captor.getAllValues().stream().allMatch(o -> Long.valueOf(9001L).equals(o.getId())));
        verify(settleRepository).settleOrderItemSaveBatch(any());
    }

    // ==================== 售后状态判定 ====================

    @Test
    @DisplayName("售后状态: 已结算返回 SETTLED+原单ID; 未结算返回 WAIT_SETTLE; 两者皆不可撤销")
    void queryRefundSettleStateShouldReturnStates() {
        SettleOrder settled = pendingRow();
        settled.setSettled(CommonEnum.YesOrNo.YES);
        settled.setSettleRecordId(5001L);
        when(settleRepository.settleOrderListByOrderNo(ORDER_NO)).thenReturn(List.of(settled));
        when(settleRepository.settleOrderItemList(ORDER_ID)).thenReturn(List.of(goodsDetail()));
        RefundSettleStateVO state = settleDomain.queryRefundSettleState(ORDER_NO, SKU_ID);
        assertEquals(SettleEnum.State.SETTLED, state.getState());
        assertEquals(5001L, state.getSettleRecordId());
        // 撤销路径已随容器改发货才建而废除
        assertEquals(false, state.isRevocable());

        when(settleRepository.settleOrderListByOrderNo(ORDER_NO)).thenReturn(List.of(pendingRow()));
        RefundSettleStateVO waitState = settleDomain.queryRefundSettleState(ORDER_NO, SKU_ID);
        assertEquals(SettleEnum.State.WAIT_SETTLE, waitState.getState());
        assertEquals(false, waitState.isRevocable());
    }

    @Test
    @DisplayName("售后状态: 该 SKU 属另一 SPU 行时按 SKU 定位, 不错拿他行")
    void queryRefundSettleStateShouldLocateRowBySku() {
        SettleOrder otherSpu = pendingRow();
        otherSpu.setId(7777L);
        otherSpu.setSettled(CommonEnum.YesOrNo.YES);
        otherSpu.setSettleRecordId(5001L);
        SettleOrder ownSpu = pendingRow();
        when(settleRepository.settleOrderListByOrderNo(ORDER_NO)).thenReturn(List.of(otherSpu, ownSpu));
        // 只有 ownSpu 行含该 SKU 的商品明细
        when(settleRepository.settleOrderItemList(7777L)).thenReturn(Collections.emptyList());
        when(settleRepository.settleOrderItemList(ORDER_ID)).thenReturn(List.of(goodsDetail()));

        RefundSettleStateVO state = settleDomain.queryRefundSettleState(ORDER_NO, SKU_ID);

        assertEquals(SettleEnum.State.WAIT_SETTLE, state.getState());
        assertEquals(ORDER_ID, state.getWaitSettleId());
    }

    @Test
    @DisplayName("售后状态: 无结算行或单号为空时返回 NONE")
    void queryRefundSettleStateShouldReturnNoneWhenNoRow() {
        when(settleRepository.settleOrderListByOrderNo(ORDER_NO)).thenReturn(Collections.emptyList());
        assertEquals(SettleEnum.State.NONE, settleDomain.queryRefundSettleState(ORDER_NO, SKU_ID).getState());
        assertEquals(SettleEnum.State.NONE, settleDomain.queryRefundSettleState("", SKU_ID).getState());
    }

    // ==================== 建行快照 ====================

    @Test
    @DisplayName("建行快照: 回填订单主键、下单与支付时间、SPU 审核通过时间")
    void forwardNodeShouldFillSnapshots() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "21"));
        LocalDateTime orderCreateTime = LocalDateTime.of(2026, 10, 20, 8, 0);
        LocalDateTime payTime = LocalDateTime.of(2026, 10, 20, 8, 5);
        OrderDTO order = new OrderDTO();
        order.setId(ORDER_ID);
        order.setCreateTime(orderCreateTime);
        order.setPayTime(payTime);
        when(orderRepository.order(any())).thenReturn(order);
        LocalDateTime auditPassTime = LocalDateTime.of(2026, 10, 2, 10, 0);
        stubSpuAuditPassTime(auditPassTime);

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        SettleOrder saved = firstSaved();
        assertEquals(ORDER_ID, saved.getOrderId());
        assertEquals(orderCreateTime, saved.getCreateOrderTime());
        assertEquals(payTime, saved.getPayTime());
        assertEquals(auditPassTime, saved.getSpuAuditPassTime());
        assertEquals(SPU_ID, saved.getSpuId());
    }

    @Test
    @DisplayName("快照幂等: 存量行快照齐全时不再回查 order 与 goods")
    void existingSnapshotShouldSkipQueries() {
        SettleOrder exist = pendingRow();
        exist.setOrderId(8888L);
        exist.setCreateOrderTime(LocalDateTime.of(2026, 10, 1, 9, 0));
        exist.setPayTime(LocalDateTime.of(2026, 10, 1, 9, 1));
        exist.setSpuAuditPassTime(LocalDateTime.of(2026, 10, 2, 9, 0));
        exist.setSettleDate(LocalDate.of(2026, 10, 21));
        exist.setSettleType(EarningsEnum.SettleType.RECEIVE.getCode());
        when(settleRepository.settleOrderBySupplierSpu(ORDER_NO, SUPPLIER_ID, SPU_ID, SettleEnum.Scene.FORWARD, 0L)).thenReturn(exist);

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        verify(orderRepository, never()).order(any());
//        verify(goodsApi, never()).apiSpuVOList(any(), anyList());
    }

    @Test
    @DisplayName("快照缺失: order 与 goods 都查不到时不阻断建行, 结算日仍正常推算")
    void missingSourcesShouldNotBlockSave() {
        when(settleRepository.settleOrderBySupplierSpu(any(), any(), any(), any(), any())).thenReturn(null);
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID))
                .thenReturn(monthly(EarningsEnum.SettleType.RECEIVE, null, "21"));
        when(orderRepository.order(any())).thenReturn(null);
//        when(goodsApi.apiSpuVOList(any(), anyList())).thenReturn(Collections.emptyList());

        settleDomain.saveSettleOrderOnNode(nodeCommand(SettleEnum.Node.RECEIVE,
                LocalDateTime.of(2026, 10, 21, 10, 30), goodsItem(SPU_ID, 3000L, 1)));

        SettleOrder saved = firstSaved();
        assertNull(saved.getOrderId());
        assertNull(saved.getPayTime());
        assertNull(saved.getSpuAuditPassTime());
        assertEquals(LocalDate.of(2026, 10, 21), saved.getSettleDate());
    }

    // ==================== helper ====================

    /**
     * 取首次落库的待结算行
     *
     * @return 该行
     */
    private SettleOrder firstSaved() {
        ArgumentCaptor<SettleOrder> captor = ArgumentCaptor.forClass(SettleOrder.class);
        verify(settleRepository, atLeastOnce()).settleOrderSave(captor.capture());
        return captor.getAllValues().get(0);
    }

    /**
     * 取全部落库批次的明细并合并
     *
     * <p>{@code replaceOrderItems} 按明细来源分组各存一批, 且分组顺序不定, 故断言前须合并。</p>
     *
     * @param expectedBatches 期望的批次调用次数
     * @return 合并后的明细
     */
    private List<SettleOrderItem> capturedSavedItems(int expectedBatches) {
        ArgumentCaptor<List<SettleOrderItem>> captor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository, times(expectedBatches)).settleOrderItemSaveBatch(captor.capture());
        return captor.getAllValues().stream().flatMap(List::stream).toList();
    }

    /**
     * 已结算正向行构造
     *
     * @return 已结算行
     */
    private SettleOrder settledRow() {
        SettleOrder order = pendingRow();
        order.setSettled(CommonEnum.YesOrNo.YES);
        order.setSettleRecordId(5001L);
        return order;
    }

    /**
     * 装配正向行定位
     *
     * @param forward 正向行
     */
    private void stubForward(SettleOrder forward) {
        when(settleRepository.settleOrderBySupplierSpu(ORDER_NO, SUPPLIER_ID, SPU_ID, SettleEnum.Scene.FORWARD, 0L)).thenReturn(forward);
    }

    /**
     * 装配该 SKU 的正向商品明细 (供运费折算与商品快照回查)
     *
     * @param goodsCents   货款 (分)
     * @param freightCents 运费 (分)
     * @param skuCount     件数
     */
    private void stubForwardSkuItem(long goodsCents, long freightCents, int skuCount) {
        SettleOrderItem goods = new SettleOrderItem();
        goods.setId(1L);
        goods.setItemSource(0);
        goods.setSkuId(SKU_ID);
        goods.setSpuId(SPU_ID);
        goods.setSkuCount(skuCount);
        goods.setGoodsAmount(Money.of(goodsCents));
        goods.setFreightAmount(Money.of(freightCents));
        goods.setSpuName("测试商品");
        goods.setSpuImg("https://cdn/spu.png");
        when(settleRepository.settleOrderItemListByOrderSku(ORDER_NO, SKU_ID)).thenReturn(List.of(goods));
    }

    /**
     * 把次日构造成该供应商的结算日, 使反向行结算日断言不随"今天"漂移
     */
    private void stubNextDayAsBillDay() {
        when(settleRepository.querySupplierSettlementConfig(SUPPLIER_ID)).thenReturn(monthly(
                EarningsEnum.SettleType.RECEIVE, null,
                String.valueOf(LocalDate.now().plusDays(1).getDayOfMonth())));
    }

    /**
     * 冲正明细构造
     *
     * @param skuId 该冲正项所属 SKU
     * @return 冲正明细
     */
    private SettleOrderItem refundDetail(Long skuId) {
        SettleOrderItem item = new SettleOrderItem();
        item.setItemSource(2);
        item.setRefundId(REFUND_ID);
        item.setSkuId(skuId);
        return item;
    }

    /**
     * 未结算正向行构造
     *
     * @return 待结算行
     */
    private SettleOrder pendingRow() {
        SettleOrder order = new SettleOrder();
        order.setId(ORDER_ID);
        order.setSupplierId(SUPPLIER_ID);
        order.setSpuId(SPU_ID);
        order.setOrderNo(ORDER_NO);
        order.setSettleScene(0);
        order.setReverseRef(0L);
        order.setSettled(CommonEnum.YesOrNo.NO);
        return order;
    }

    /**
     * 该 SKU 的商品明细构造 (供按 SKU 定位行用)
     *
     * @return 明细
     */
    private SettleOrderItem goodsDetail() {
        SettleOrderItem item = new SettleOrderItem();
        item.setItemSource(0);
        item.setSkuId(SKU_ID);
        item.setSpuId(SPU_ID);
        return item;
    }

    /**
     * MONTH_ONLY 账期配置构造
     *
     * @param settleType 订单结算节点
     * @param delayDay   完成后N天
     * @param dataOne    每月结算日; null 走回退
     * @return 配置
     */
    private SettlementConfigVO monthly(EarningsEnum.SettleType settleType, Integer delayDay, String dataOne) {
        SettlementConfigVO config = new SettlementConfigVO();
        config.setOrderType(settleType);
        config.setOrderTypeDay(delayDay);
        config.setDataType(EarningsEnum.DataType.MONTH_ONLY);
        config.setDataOne(dataOne);
        return config;
    }

    /**
     * 打桩 SPU 审核通过时间
     *
     * @param auditPassTime 审核通过时间; null 表示商品侧无该时间
     */
    private void stubSpuAuditPassTime(LocalDateTime auditPassTime) {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setAuditPassTime(auditPassTime);
//        when(goodsApi.apiSpuVOList(eq(null), anyList())).thenReturn(List.of(spu));
    }

    /**
     * 节点入参构造 (单商品明细)
     *
     * @param node     节点
     * @param nodeTime 节点时间
     * @param item     明细
     * @return 节点入参
     */
    private SettleOrderNodeCommand nodeCommand(SettleEnum.Node node, LocalDateTime nodeTime,
                                               SettleOrderItemCommand item) {
        SettleOrderNodeCommand command = baseCommand(node, nodeTime);
        command.setItems(Collections.singletonList(item));
        return command;
    }

    /**
     * 节点入参骨架构造 (不含明细)
     *
     * @param node     节点
     * @param nodeTime 节点时间
     * @return 节点入参
     */
    private SettleOrderNodeCommand baseCommand(SettleEnum.Node node, LocalDateTime nodeTime) {
        SettleOrderNodeCommand command = new SettleOrderNodeCommand();
        command.setOrderNo(ORDER_NO);
        command.setSupplierId(SUPPLIER_ID);
        command.setNode(node);
        command.setNodeTime(nodeTime);
        return command;
    }

    /**
     * 商品明细构造
     *
     * @param spuId       所属 SPU
     * @param goodsAmount 货款 (分)
     * @param skuCount    件数
     * @return 明细
     */
    private SettleOrderItemCommand goodsItem(Long spuId, long goodsAmount, int skuCount) {
        SettleOrderItemCommand item = new SettleOrderItemCommand();
        item.setSupplierId(SUPPLIER_ID);
        item.setSkuOrderId(ORDER_ID);
        item.setSpuId(spuId);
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
        return reverseCommand(reverseAmount, 1);
    }

    /**
     * 反向结算入参构造 (指定售后件数)
     *
     * @param reverseAmount 冲正金额
     * @param skuCount      售后件数
     * @return 入参
     */
    private ReverseSettleCommand reverseCommand(Money reverseAmount, int skuCount) {
        ReverseSettleCommand command = new ReverseSettleCommand();
        command.setOrderNo(ORDER_NO);
        command.setSupplierId(SUPPLIER_ID);
        command.setSpuId(SPU_ID);
        command.setSkuId(SKU_ID);
        command.setSkuCount(skuCount);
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
                                 OrderRepository orderRepository, GoodsApi goodsApi,
                                 SettleCycleProperties settleCycleProperties) {
            super(settleRepository, localMessageApi, orderRepository, goodsApi, settleCycleProperties);
        }

        @Override
        protected String generateSettleRecordCode() {
            return "SETTLE-TEST-" + (++seq);
        }
    }
}
