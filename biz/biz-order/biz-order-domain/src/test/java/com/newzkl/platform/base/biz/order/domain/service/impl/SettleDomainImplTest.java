package com.newzkl.platform.base.biz.order.domain.service.impl;

import cn.hutool.core.date.DateUtil;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrderWait;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordItemDTO;
import com.newzkl.platform.base.biz.order.model.enums.RefundSettleStateEnum;
import com.newzkl.platform.base.biz.order.model.enums.SettleRecordTypeEnum;
import com.newzkl.platform.base.biz.order.model.req.ReverseSettleCommand;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderWaitQuery;
import com.newzkl.platform.base.biz.order.model.res.RevokeWaitSettleRes;
import com.newzkl.platform.base.biz.order.model.res.ReverseSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.ExecuteSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundSettleStateVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderWaitVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SettleDomainImpl} 反向结算 / 退款结算状态 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器, 不连数据库。
 * 覆盖: 反向待结算行创建 (type=2 / 次日生效 / 正数金额)、按 refundId+skuId 幂等、
 * 退款时点三态判定、待结算撤销与已结算信号、job 汇总时的正反向拆单与金额抵扣。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("结算领域服务-反向结算")
class SettleDomainImplTest {

    private static final Long SUPPLIER_ID = 7001L;
    private static final Long SPU_ID = 8001L;
    private static final Long SKU_ID = 9001L;
    private static final Long REFUND_ID = 6001L;
    private static final Long SOURCE_RECORD_ID = 5001L;
    private static final String ORDER_NO = "ORD20261020001";

    @Mock
    private SettleRepository settleRepository;

    @Mock
    private LocalMessageApi localMessageApi;

    private SettleDomainImpl settleDomain;

    @BeforeEach
    void setUp() {
        settleDomain = new TestableSettleDomainImpl(settleRepository, localMessageApi);
    }

    /**
     * 可测子类: 覆写结算单号生成, 脱离 Spring 运行时配置
     */
    private static class TestableSettleDomainImpl extends SettleDomainImpl {

        /**
         * 单号自增序号
         */
        private int seq;

        TestableSettleDomainImpl(SettleRepository settleRepository, LocalMessageApi localMessageApi) {
            super(settleRepository, localMessageApi);
        }

        @Override
        protected String generateSettleRecordCode() {
            return "SETTLE-TEST-" + (++seq);
        }
    }

    @Test
    @DisplayName("创建反向待结算行: type=2, 金额正数, 次日 0 点生效, 回填原结算单")
    void createReverseSettleShouldWriteNextDayReverseWait() {
        when(settleRepository.querySettleOrderWait(any())).thenReturn(Collections.emptyList());
        SettleRecordVO source = new SettleRecordVO();
        source.setId(SOURCE_RECORD_ID);
        source.setSupplierId(SUPPLIER_ID);
        when(settleRepository.settleRecordVO(SOURCE_RECORD_ID)).thenReturn(source);

        ReverseSettleCommand command = buildCommand(Money.of(3000L));
        ReverseSettleRes res = settleDomain.createReverseSettle(command);

        assertFalse(res.isExisted(), "首次创建不应命中幂等");
        assertNotNull(res.getReverseWaitSettleId());
        assertNextDayStart(res.getSettleTimeNode());

        ArgumentCaptor<List<SettleOrderWait>> captor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository).settleOrderWaitSaveBatch(captor.capture());
        assertEquals(1, captor.getValue().size());
        SettleOrderWait saved = captor.getValue().get(0);
        assertEquals(2, saved.getType(), "冲正行类型必须为 2");
        assertEquals(3000L, saved.getOrderMoney().getCent(), "冲正金额按正数存储");
        assertEquals(REFUND_ID, saved.getRefundId());
        assertEquals(RefundEnum.State.SUCCESS, saved.getRefundState());
        assertEquals(SOURCE_RECORD_ID, saved.getSourceSettleRecordId());
        assertEquals(CommonEnum.YesOrNo.NO, saved.getSettleState(), "新行必须待结算");
        assertEquals(ORDER_NO, saved.getOrderNo());
        assertEquals(SUPPLIER_ID, saved.getSupplierId());
        assertEquals(SPU_ID, saved.getSpuId());
        assertEquals(SKU_ID, saved.getSkuId());
        assertEquals(1, saved.getSkuCount());
    }

    @Test
    @DisplayName("创建反向待结算行: 同 refundId + skuId 幂等, 不重复落库")
    void createReverseSettleShouldBeIdempotentByRefundAndSku() {
        SettleOrderWaitVO exist = new SettleOrderWaitVO();
        exist.setId(123L);
        when(settleRepository.querySettleOrderWait(any())).thenReturn(Collections.singletonList(exist));

        ReverseSettleRes res = settleDomain.createReverseSettle(buildCommand(Money.of(3000L)));

        assertTrue(res.isExisted(), "重复调用应命中幂等");
        assertEquals(123L, res.getReverseWaitSettleId());
        verify(settleRepository, never()).settleOrderWaitSaveBatch(any());
    }

    @Test
    @DisplayName("创建反向待结算行: 缺供应商/SPU/SKU 或金额非正时报参数异常")
    void createReverseSettleShouldRejectInvalidCommand() {
        ReverseSettleCommand noSupplier = buildCommand(Money.of(3000L));
        noSupplier.setSupplierId(null);
        assertThrows(PlatformException.class, () -> settleDomain.createReverseSettle(noSupplier));

        ReverseSettleCommand zeroAmount = buildCommand(Money.ZERO);
        assertThrows(PlatformException.class, () -> settleDomain.createReverseSettle(zeroAmount));

        ReverseSettleCommand negativeAmount = buildCommand(Money.ZERO.subtract(Money.of(1L)));
        assertThrows(PlatformException.class, () -> settleDomain.createReverseSettle(negativeAmount));
    }

    @Test
    @DisplayName("退款结算状态: 无记录返回 NONE")
    void queryRefundSettleStateShouldReturnNoneWhenNoWait() {
        when(settleRepository.querySettleOrderWait(any())).thenReturn(Collections.emptyList());

        RefundSettleStateVO state = settleDomain.queryRefundSettleState(ORDER_NO, SKU_ID);

        assertEquals(RefundSettleStateEnum.NONE, state.getState());
        assertNull(state.getSettleRecordId());
        assertFalse(state.isRevocable());
    }

    @Test
    @DisplayName("退款结算状态: 存在未结算正向行返回 WAIT_SETTLE 且可撤销")
    void queryRefundSettleStateShouldReturnWaitSettle() {
        SettleOrderWaitVO waiting = new SettleOrderWaitVO();
        waiting.setId(11L);
        waiting.setType(0);
        waiting.setSettleState(CommonEnum.YesOrNo.NO);
        when(settleRepository.querySettleOrderWait(any())).thenReturn(Collections.singletonList(waiting));

        RefundSettleStateVO state = settleDomain.queryRefundSettleState(ORDER_NO, SKU_ID);

        assertEquals(RefundSettleStateEnum.WAIT_SETTLE, state.getState());
        assertEquals(11L, state.getWaitSettleId());
        assertEquals(0, state.getWaitSettleType());
        assertTrue(state.isRevocable());
        assertNull(state.getSettleRecordId());
    }

    @Test
    @DisplayName("退款结算状态: 已结算行返回 SETTLED 并带原结算单 ID")
    void queryRefundSettleStateShouldReturnSettledWithRecordId() {
        SettleOrderWaitVO settled = new SettleOrderWaitVO();
        settled.setId(12L);
        settled.setType(0);
        settled.setSettleState(CommonEnum.YesOrNo.YES);
        settled.setSettleRecordId(SOURCE_RECORD_ID);
        when(settleRepository.querySettleOrderWait(any())).thenReturn(Collections.singletonList(settled));

        RefundSettleStateVO state = settleDomain.queryRefundSettleState(ORDER_NO, SKU_ID);

        assertEquals(RefundSettleStateEnum.SETTLED, state.getState());
        assertEquals(SOURCE_RECORD_ID, state.getSettleRecordId(), "已结算需回传原结算单 ID 供反向单关联");
        assertFalse(state.isRevocable());
    }

    @Test
    @DisplayName("撤销待结算: 删除未结算行, 第二次调用幂等返回 0")
    void revokeWaitSettleShouldBeIdempotent() {
        SettleOrderWaitVO waiting = new SettleOrderWaitVO();
        waiting.setId(21L);
        waiting.setType(0);
        waiting.setSettleState(CommonEnum.YesOrNo.NO);
        // 第一次: 未结算查询命中 1 行, 已结算查询为空; 第二次: 两次查询均为空
        when(settleRepository.querySettleOrderWait(any()))
                .thenReturn(Collections.singletonList(waiting))
                .thenReturn(Collections.emptyList())
                .thenReturn(Collections.emptyList())
                .thenReturn(Collections.emptyList());
        when(settleRepository.revokeWaitSettleOrder(any(), any()))
                .thenReturn(1)
                .thenReturn(0);

        RevokeWaitSettleRes first = settleDomain.revokeWaitSettle(ORDER_NO, SKU_ID);
        assertEquals(1, first.getRevokedCount());
        assertFalse(first.isHasSettleRecord());
        assertFalse(first.isNeedReverseSettle());

        RevokeWaitSettleRes second = settleDomain.revokeWaitSettle(ORDER_NO, SKU_ID);
        assertEquals(0, second.getRevokedCount(), "重复撤销应为 0 (幂等)");

        ArgumentCaptor<List<Long>> idCaptor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository, times(1)).revokeWaitSettleOrder(idCaptor.capture(), eq(List.of(0, 1)));
        assertEquals(List.of(21L), idCaptor.getAllValues().get(0));
    }

    @Test
    @DisplayName("撤销待结算: 已存在结算单时不删除, 返回需反向结算信号")
    void revokeWaitSettleShouldSignalReverseWhenSettled() {
        SettleOrderWaitVO settled = new SettleOrderWaitVO();
        settled.setId(22L);
        settled.setType(0);
        settled.setSettleState(CommonEnum.YesOrNo.YES);
        settled.setSettleRecordId(SOURCE_RECORD_ID);
        // 未结算查询为空; 已结算查询命中
        when(settleRepository.querySettleOrderWait(any()))
                .thenReturn(Collections.emptyList())
                .thenReturn(Collections.singletonList(settled));

        RevokeWaitSettleRes res = settleDomain.revokeWaitSettle(ORDER_NO, SKU_ID);

        assertEquals(0, res.getRevokedCount());
        assertTrue(res.isHasSettleRecord());
        assertEquals(SOURCE_RECORD_ID, res.getSettleRecordId());
        assertTrue(res.isNeedReverseSettle());
        assertFalse(res.isPaid(), "pay_state 未落地, 打款状态按未知处理");
        verify(settleRepository, never()).revokeWaitSettleOrder(any(), any());
    }

    @Test
    @DisplayName("job 汇总: 正向单 + 反向单分别落库, 净额抵扣, 待结算行各回各单")
    void executeSettle2ShouldSplitNormalAndReverseRecords() {
        SettleOrderWaitVO normalWait = new SettleOrderWaitVO();
        normalWait.setId(31L);
        normalWait.setType(0);
        normalWait.setSupplierId(SUPPLIER_ID);
        normalWait.setSpuId(SPU_ID);
        normalWait.setSkuId(SKU_ID);
        normalWait.setSkuCount(2);
        normalWait.setOrderMoney(Money.of(10000L));
        normalWait.setSettleState(CommonEnum.YesOrNo.NO);

        SettleOrderWaitVO reverseWait = new SettleOrderWaitVO();
        reverseWait.setId(32L);
        reverseWait.setType(2);
        reverseWait.setSupplierId(SUPPLIER_ID);
        reverseWait.setSpuId(SPU_ID);
        reverseWait.setSkuId(SKU_ID);
        reverseWait.setSkuCount(1);
        reverseWait.setOrderMoney(Money.of(3000L));
        reverseWait.setRefundId(REFUND_ID);
        reverseWait.setSourceSettleRecordId(SOURCE_RECORD_ID);
        reverseWait.setSettleState(CommonEnum.YesOrNo.NO);

        List<SettleOrderWaitVO> waitList = new ArrayList<>();
        waitList.add(normalWait);
        waitList.add(reverseWait);
        LocalDateTime settleTime = LocalDateTime.now();

        ExecuteSettleRes res = settleDomain.executeSettle2(SUPPLIER_ID, waitList, settleTime);

        assertEquals(7000L, res.getSettleMoneyTotal().getCent(), "净额 = 正向 100 - 反向 30");
        assertEquals(-3000L, res.getReverseSettleMoneyTotal().getCent(), "反向结算金额取负");
        assertNotNull(res.getReverseSettleRecordCode());

        ArgumentCaptor<SettleRecordDTO> recordCaptor = ArgumentCaptor.forClass(SettleRecordDTO.class);
        verify(settleRepository, times(2)).settleRecordSave(recordCaptor.capture());
        List<SettleRecordDTO> records = recordCaptor.getAllValues();
        SettleRecordDTO normalRecord = records.get(0);
        SettleRecordDTO reverseRecord = records.get(1);
        assertEquals(SettleRecordTypeEnum.NORMAL.getCode(), normalRecord.getRecordType());
        assertEquals(10000L, normalRecord.getSettleMoney().getCent());
        assertNull(normalRecord.getReverseOfRecordId(), "正常单不带原结算单关联");
        assertEquals(SettleRecordTypeEnum.REVERSE.getCode(), reverseRecord.getRecordType());
        assertEquals(-3000L, reverseRecord.getSettleMoney().getCent());
        assertEquals(3000L, reverseRecord.getRefundAmount().getCent());
        assertEquals(SOURCE_RECORD_ID, reverseRecord.getReverseOfRecordId(), "反向单必须回填原结算单");

        // 明细: 正常单 1 条正数, 反向单 1 条负数
        ArgumentCaptor<List<SettleRecordItemDTO>> itemCaptor = ArgumentCaptor.forClass(List.class);
        verify(settleRepository, times(2)).settleRecordItemSaveBatch(itemCaptor.capture());
        List<SettleRecordItemDTO> normalItems = itemCaptor.getAllValues().get(0);
        List<SettleRecordItemDTO> reverseItems = itemCaptor.getAllValues().get(1);
        assertEquals(10000L, normalItems.get(0).getSettleMoney().getCent());
        assertEquals(-3000L, reverseItems.get(0).getSettleMoney().getCent());
        assertTrue(reverseItems.get(0).getSkuSettleDetail().contains("-"), "反向明细金额应为负数");

        // 待结算行: 正向行挂正常单, 反向行挂反向单
        ArgumentCaptor<List<Long>> waitIdsCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<Long> recordIdCaptor = ArgumentCaptor.forClass(Long.class);
        verify(settleRepository, times(2)).settleOrderWaitEditForExecuteSettle(
                waitIdsCaptor.capture(), eq(CommonEnum.YesOrNo.YES), eq(settleTime), recordIdCaptor.capture());
        assertEquals(List.of(31L), waitIdsCaptor.getAllValues().get(0));
        assertEquals(List.of(32L), waitIdsCaptor.getAllValues().get(1));
        assertEquals(normalRecord.getId(), recordIdCaptor.getAllValues().get(0));
        assertEquals(reverseRecord.getId(), recordIdCaptor.getAllValues().get(1));

        // BI 事件: 两次 (正常 + 反向), 反向金额为负
        verify(localMessageApi, times(2)).publishSettleDone(anyLong(), eq(SUPPLIER_ID), any(), eq(settleTime));
    }

    @Test
    @DisplayName("job 汇总: 仅反向行时不落空正常单")
    void executeSettle2ShouldNotCreateEmptyNormalRecordForReverseOnlyBatch() {
        SettleOrderWaitVO reverseWait = new SettleOrderWaitVO();
        reverseWait.setId(41L);
        reverseWait.setType(2);
        reverseWait.setSupplierId(SUPPLIER_ID);
        reverseWait.setSpuId(SPU_ID);
        reverseWait.setSkuId(SKU_ID);
        reverseWait.setSkuCount(1);
        reverseWait.setOrderMoney(Money.of(500L));
        reverseWait.setSourceSettleRecordId(SOURCE_RECORD_ID);

        ExecuteSettleRes res = settleDomain.executeSettle2(
                SUPPLIER_ID, Collections.singletonList(reverseWait), LocalDateTime.now());

        assertEquals(-500L, res.getSettleMoneyTotal().getCent());
        ArgumentCaptor<SettleRecordDTO> recordCaptor = ArgumentCaptor.forClass(SettleRecordDTO.class);
        verify(settleRepository, times(1)).settleRecordSave(recordCaptor.capture());
        assertEquals(SettleRecordTypeEnum.REVERSE.getCode(), recordCaptor.getValue().getRecordType());
    }

    /**
     * 构造合法反向结算入参
     *
     * @param reverseAmount 冲正金额
     * @return 反向结算入参
     */
    private ReverseSettleCommand buildCommand(Money reverseAmount) {
        ReverseSettleCommand command = new ReverseSettleCommand();
        command.setOrderNo(ORDER_NO);
        command.setSupplierId(SUPPLIER_ID);
        command.setSpuId(SPU_ID);
        command.setSkuId(SKU_ID);
        command.setSkuCount(1);
        command.setRefundId(REFUND_ID);
        command.setRefundState(RefundEnum.State.SUCCESS);
        command.setReverseAmount(reverseAmount);
        command.setSourceSettleRecordId(SOURCE_RECORD_ID);
        return command;
    }

    /**
     * 断言结算时间节点为次日 0 点
     *
     * @param settleTimeNode 时间节点毫秒时间戳
     */
    private void assertNextDayStart(Long settleTimeNode) {
        assertNotNull(settleTimeNode);
        LocalDateTime nodeTime = DateUtil.toLocalDateTime(new Date(settleTimeNode));
        assertEquals(0, nodeTime.getHour());
        assertEquals(0, nodeTime.getMinute());
        assertEquals(0, nodeTime.getSecond());
        assertEquals(0, nodeTime.getNano());
        assertEquals(LocalDate.now().plusDays(1), nodeTime.toLocalDate());
    }
}
