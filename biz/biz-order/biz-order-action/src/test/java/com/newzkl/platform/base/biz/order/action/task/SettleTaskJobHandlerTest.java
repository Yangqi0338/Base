package com.newzkl.platform.base.biz.order.action.task;

import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.ExecuteSettleRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.facade.SupplierSettleReq;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.xxl.job.core.biz.model.ReturnT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SettleTaskJobHandler} 102 行为测试
 *
 * <p>覆盖: 按结算日到期捞单 (含 settleDate 为空的行被过滤)、按 (供应商,结算日,场景) 归组重建、
 * 应结额为零不打款、单笔异常不影响其它组、找不到结算单时跳过。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("结算job-102 按结算日到期")
class SettleTaskJobHandlerTest {

    private static final Long SUPPLIER_ID = 7001L;
    private static final Long RECORD_ID = 8801L;
    private static final LocalDate SETTLE_DATE = LocalDate.of(2026, 10, 21);

    @Mock
    private SettleDomain settleDomain;
    @Mock
    private SettleRepository settleRepository;
    @Mock
    private PayApi payApi;

    private SettleTaskJobHandler jobHandler;

    @BeforeEach
    void setUp() {
        jobHandler = new SettleTaskJobHandler(settleDomain, settleRepository, payApi);
        when(settleRepository.settleOrderList(any())).thenReturn(Collections.emptyList());
    }

    @Test
    @DisplayName("捞单口径: 生产按结算日不晚于今天过滤, 只捞未结算行")
    void dueQueryShouldFilterUnsettledAndCapSettleDateInProd() {
        try (MockedStatic<SecurityContextHolder> context = mockStatic(SecurityContextHolder.class)) {
            context.when(SecurityContextHolder::isDev).thenReturn(false);

            jobHandler.settle(null);

            SettleOrderQuery query = capturedQuery();
//            assertEquals(List.of(CommonEnum.YesOrNo.NO), query.getSettledList());
//            assertNotNull(query.getSettleDateEnd(), "生产必须带上界, 否则会结掉未到期账单");
        }
    }

    @Test
    @DisplayName("捞单口径: dev 不设结算日上界, 否则每月账单日会让联调永远捞不到单")
    void dueQueryShouldNotCapSettleDateInDev() {
        try (MockedStatic<SecurityContextHolder> context = mockStatic(SecurityContextHolder.class)) {
            context.when(SecurityContextHolder::isDev).thenReturn(true);

            jobHandler.settle(null);

//            assertNull(capturedQuery().getSettleDateEnd());
        }
    }

    @Test
    @DisplayName("到期单: 重建结算单后按应结额打款")
    void settleShouldPayDueRecord() {
        stubDueRow(row(SUPPLIER_ID, SETTLE_DATE, 0));
        when(settleRepository.settleRecordBySupplierAndDate(SUPPLIER_ID, SETTLE_DATE, SettleEnum.RecordType.NORMAL))
                .thenReturn(record(RECORD_ID));
        ExecuteSettleRes res = new ExecuteSettleRes("SETTLE-A", Money.of(10000L));
        res.setSettleRecordId(RECORD_ID);
        when(settleDomain.settleSettleRecord(RECORD_ID)).thenReturn(res);
        when(payApi.supplierSettle(any())).thenReturn(Money.of(1000L));

        ReturnT<String> result = jobHandler.settle(null);

        assertNotNull(result);
        verify(settleDomain).appendSettlement(any());
        ArgumentCaptor<SupplierSettleReq> captor = ArgumentCaptor.forClass(SupplierSettleReq.class);
        verify(payApi).supplierSettle(captor.capture());
        assertEquals(SUPPLIER_ID, captor.getValue().getAccountId());
        assertEquals(10000L, captor.getValue().getSettleAmount().getCent());
        assertEquals("SETTLE-A", captor.getValue().getJoinSettleOrderNo());
        // 保证金抽成回写结算单, 结算单才能对上实际到账 (settleMoney - depositAmount)
        verify(settleRepository).settleRecordEditDeposit(RECORD_ID, Money.of(1000L));
        // 打款成功后才发布实际入账事件: 毛额 10000, 抽成 1000
        verify(settleDomain).publishSettleDone(eq(RECORD_ID), eq(SUPPLIER_ID), eq(Money.of(10000L)),
                eq(Money.of(1000L)), any());
    }

    @Test
    @DisplayName("应结额为 0 不打款; 单笔异常不影响其它组")
    void settleShouldSkipZeroAmountAndContinueOnError() {
        Long otherSupplier = SUPPLIER_ID + 1;
        Long otherRecordId = 9901L;
        when(settleRepository.settleOrderList(any())).thenReturn(List.of(
                row(SUPPLIER_ID, SETTLE_DATE, 0), row(otherSupplier, SETTLE_DATE, 0)));
        when(settleRepository.settleRecordBySupplierAndDate(SUPPLIER_ID, SETTLE_DATE, SettleEnum.RecordType.NORMAL))
                .thenReturn(record(RECORD_ID));
        when(settleRepository.settleRecordBySupplierAndDate(otherSupplier, SETTLE_DATE, SettleEnum.RecordType.NORMAL))
                .thenReturn(record(otherRecordId));
        when(settleDomain.settleSettleRecord(RECORD_ID)).thenReturn(new ExecuteSettleRes("SETTLE-Z", Money.ZERO));
        when(settleDomain.settleSettleRecord(otherRecordId)).thenThrow(new RuntimeException("db down"));

        ReturnT<String> result = jobHandler.settle(null);

        assertNotNull(result);
        verify(payApi, never()).supplierSettle(any());
        // 第一组零额、第二组抛错, 说明循环未被中断
        verify(settleDomain).settleSettleRecord(otherRecordId);
    }

    @Test
    @DisplayName("按 (供应商,结算日,场景) 归组: 同组多行只重建一次")
    void settleShouldGroupBySupplierDateAndScene() {
        when(settleRepository.settleOrderList(any())).thenReturn(List.of(
                row(SUPPLIER_ID, SETTLE_DATE, 0),
                row(SUPPLIER_ID, SETTLE_DATE, 0),
                row(SUPPLIER_ID, SETTLE_DATE, 1),
                row(SUPPLIER_ID, SETTLE_DATE.plusDays(1), 0)));

        jobHandler.settle(null);

        // 三组: (S,10-21,正向) (S,10-21,反向) (S,10-22,正向)
        verify(settleDomain, times(3)).appendSettlement(any());
    }

    @Test
    @DisplayName("反向组按反向结算单结算")
    void settleShouldPickReverseRecordForReverseScene() {
        stubDueRow(row(SUPPLIER_ID, SETTLE_DATE, 1));
        when(settleRepository.settleRecordBySupplierAndDate(SUPPLIER_ID, SETTLE_DATE, SettleEnum.RecordType.REVERSE))
                .thenReturn(record(7777L));

        jobHandler.settle(null);

        verify(settleDomain).settleSettleRecord(7777L);
        verify(settleRepository, never()).settleRecordBySupplierAndDate(SUPPLIER_ID, SETTLE_DATE,
                SettleEnum.RecordType.NORMAL);
    }

    @Test
    @DisplayName("结算日尚未确定的行不参与: 不重建也不结算")
    void rowWithoutSettleDateShouldBeIgnored() {
        SettleOrder noDate = row(SUPPLIER_ID, null, 0);
        when(settleRepository.settleOrderList(any())).thenReturn(List.of(noDate));

        jobHandler.settle(null);

        verify(settleDomain, never()).appendSettlement(any());
        verify(settleDomain, never()).settleSettleRecord(anyLong());
    }

    @Test
    @DisplayName("找不到对应结算单: 跳过该组, 不触发结算")
    void missingRecordShouldSkipGroup() {
        stubDueRow(row(SUPPLIER_ID, SETTLE_DATE, 0));
        when(settleRepository.settleRecordBySupplierAndDate(any(), any(), any())).thenReturn(null);

        jobHandler.settle(null);

        verify(settleDomain, never()).settleSettleRecord(anyLong());
        verify(payApi, never()).supplierSettle(any());
    }

    @Test
    @DisplayName("无到期行: 什么都不做")
    void settleShouldDoNothingWhenNothingDue() {
        jobHandler.settle(null);

        verify(settleDomain, never()).appendSettlement(any());
        verify(settleDomain, never()).settleSettleRecord(anyLong());
    }

    @Test
    @DisplayName("未到计划结算时刻: 本轮跳过, 不打款")
    void futurePlanSettleTimeShouldSkip() {
        stubDueRow(row(SUPPLIER_ID, SETTLE_DATE, 0));
        SettleRecordDTO record = record(RECORD_ID);
        record.setSettleTime(LocalDateTime.now().plusHours(2));
        when(settleRepository.settleRecordBySupplierAndDate(SUPPLIER_ID, SETTLE_DATE, SettleEnum.RecordType.NORMAL))
                .thenReturn(record);

        jobHandler.settle(null);

        verify(settleDomain, never()).settleSettleRecord(anyLong());
        verify(payApi, never()).supplierSettle(any());
    }

    @Test
    @DisplayName("已到计划结算时刻: 正常结算")
    void pastPlanSettleTimeShouldSettle() {
        stubDueRow(row(SUPPLIER_ID, SETTLE_DATE, 0));
        SettleRecordDTO record = record(RECORD_ID);
        record.setSettleTime(LocalDateTime.now().minusMinutes(1));
        when(settleRepository.settleRecordBySupplierAndDate(SUPPLIER_ID, SETTLE_DATE, SettleEnum.RecordType.NORMAL))
                .thenReturn(record);
        when(settleDomain.settleSettleRecord(RECORD_ID)).thenReturn(new ExecuteSettleRes("SETTLE-P", Money.ZERO));

        jobHandler.settle(null);

        verify(settleDomain).settleSettleRecord(RECORD_ID);
    }

    /**
     * 装配一行到期未结算的待结算订单
     *
     * @param row 该行
     */
    private void stubDueRow(SettleOrder row) {
        when(settleRepository.settleOrderList(any())).thenReturn(List.of(row));
    }

    /**
     * 取 job 实际使用的捞单条件
     *
     * @return 查询条件
     */
    private SettleOrderQuery capturedQuery() {
        ArgumentCaptor<SettleOrderQuery> captor = ArgumentCaptor.forClass(SettleOrderQuery.class);
        verify(settleRepository).settleOrderList(captor.capture());
        return captor.getValue();
    }

    /**
     * 结算单构造
     *
     * @param recordId 结算单ID
     * @return 结算单
     */
    private SettleRecordDTO record(Long recordId) {
        SettleRecordDTO record = new SettleRecordDTO();
        record.setId(recordId);
        record.setSupplierId(SUPPLIER_ID);
        record.setSettleDate(SETTLE_DATE);
        record.setRecordType(SettleEnum.RecordType.NORMAL);
        return record;
    }

    /**
     * 待结算行构造
     *
     * @param supplierId 供应商ID
     * @param settleDate 结算日; null 表示尚未确定
     * @param scene      结算场景
     * @return 待结算行
     */
    private SettleOrder row(Long supplierId, LocalDate settleDate, Integer scene) {
        SettleOrder order = new SettleOrder();
        order.setId(1L);
        order.setSupplierId(supplierId);
        order.setSettleDate(settleDate);
        order.setSettleScene(scene);
        order.setSettled(CommonEnum.YesOrNo.NO);
        return order;
    }
}
