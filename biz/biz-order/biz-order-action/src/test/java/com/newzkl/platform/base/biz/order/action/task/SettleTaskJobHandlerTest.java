package com.newzkl.platform.base.biz.order.action.task;

import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.enums.SettleRecordTypeEnum;
import com.newzkl.platform.base.biz.order.model.vo.ExecuteSettleRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SupplierSettleReq;
import com.xxl.job.core.biz.model.ReturnT;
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
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SettleTaskJobHandler} 9402 两功能行为测试
 *
 * <p>覆盖: 结算昨天的结算单 (含打款/零额跳过)、今天有 settle_order 则建当天空单并 append。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("每日结算job-9402")
class SettleTaskJobHandlerTest {

    private static final Long SUPPLIER_ID = 7001L;
    private static final Long RECORD_ID = 8801L;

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
        when(settleRepository.settleRecordListByDate(any(), any())).thenReturn(Collections.emptyList());
        when(settleRepository.settleOrderList(any())).thenReturn(Collections.emptyList());
    }

    @Test
    @DisplayName("结算昨天: 正向单重构后按应结额打款")
    void settleShouldPayYesterdayRecord() {
        SettleRecordDTO record = new SettleRecordDTO();
        record.setId(RECORD_ID);
        record.setSupplierId(SUPPLIER_ID);
        when(settleRepository.settleRecordListByDate(any(), eq(SettleRecordTypeEnum.NORMAL.getCode())))
                .thenReturn(Collections.singletonList(record));
        ExecuteSettleRes res = new ExecuteSettleRes("SETTLE-A", Money.of(10000L));
        res.setSettleRecordId(RECORD_ID);
        when(settleDomain.settleSettleRecord(RECORD_ID)).thenReturn(res);

        ReturnT<String> result = jobHandler.settle(null);

        assertNotNull(result);
        ArgumentCaptor<SupplierSettleReq> captor = ArgumentCaptor.forClass(SupplierSettleReq.class);
        verify(payApi).supplierSettle(captor.capture());
        assertEquals(SUPPLIER_ID, captor.getValue().getAccountId());
        assertEquals(10000L, captor.getValue().getSettleAmount().getCent());
        assertEquals("SETTLE-A", captor.getValue().getJoinSettleOrderNo());
    }

    @Test
    @DisplayName("结算昨天: 应结额为 0 不打款; 单笔异常不影响其它单")
    void settleShouldSkipZeroAmountAndContinueOnError() {
        SettleRecordDTO zeroRecord = new SettleRecordDTO();
        zeroRecord.setId(RECORD_ID);
        zeroRecord.setSupplierId(SUPPLIER_ID);
        SettleRecordDTO errorRecord = new SettleRecordDTO();
        errorRecord.setId(9901L);
        errorRecord.setSupplierId(SUPPLIER_ID + 1);
        when(settleRepository.settleRecordListByDate(any(), eq(SettleRecordTypeEnum.NORMAL.getCode())))
                .thenReturn(List.of(zeroRecord, errorRecord));
        ExecuteSettleRes zeroRes = new ExecuteSettleRes("SETTLE-Z", Money.ZERO);
        when(settleDomain.settleSettleRecord(RECORD_ID)).thenReturn(zeroRes);
        when(settleDomain.settleSettleRecord(9901L)).thenThrow(new RuntimeException("db down"));

        ReturnT<String> result = jobHandler.settle(null);

        assertNotNull(result);
        verify(payApi, never()).supplierSettle(any());
    }

    @Test
    @DisplayName("今天有 settle_order: 按供应商+场景分组建当天空单并 append")
    void settleShouldCreateTodayEmptyRecordAndAppend() {
        SettleOrder orderA = new SettleOrder();
        orderA.setId(1L);
        orderA.setSupplierId(SUPPLIER_ID);
        orderA.setSettleScene(0);
        orderA.setSettleDate(LocalDate.now());
        SettleOrder orderB = new SettleOrder();
        orderB.setId(2L);
        orderB.setSupplierId(SUPPLIER_ID);
        orderB.setSettleScene(0);
        orderB.setSettleDate(LocalDate.now());
        SettleOrder orderC = new SettleOrder();
        orderC.setId(3L);
        orderC.setSupplierId(SUPPLIER_ID);
        orderC.setSettleScene(1);
        orderC.setSettleDate(LocalDate.now());
        when(settleRepository.settleOrderList(any())).thenReturn(List.of(orderA, orderB, orderC));

        jobHandler.settle(null);

        // 同 (supplier, scene) 只 append 一次; 两个场景共 2 次
        verify(settleDomain, org.mockito.Mockito.times(2)).appendSettlement(any());
    }

    @Test
    @DisplayName("今天无 settle_order 数据: 不创建空单")
    void settleShouldDoNothingWhenNoTodayOrder() {
        jobHandler.settle(null);

        verify(settleDomain, never()).appendSettlement(any());
        verify(settleDomain, never()).settleSettleRecord(anyLong());
    }
}
