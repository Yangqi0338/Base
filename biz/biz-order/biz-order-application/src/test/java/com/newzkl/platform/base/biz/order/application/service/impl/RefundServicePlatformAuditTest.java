package com.newzkl.platform.base.biz.order.application.service.impl;

import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.RefundDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.enums.RefundSettleStateEnum;
import com.newzkl.platform.base.biz.order.model.req.ReverseSettleCommand;
import com.newzkl.platform.base.biz.order.model.res.RefundAuditRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundItemVO;
import com.newzkl.platform.base.biz.order.model.vo.RefundSettleStateVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.MemberRefundRes;
import com.newzkl.platform.base.common.ddd.facade.SellAfterRefundReq;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 平台介入裁决与退款结算联动测试 (slug97: 97-R2 平台介入 / 97-R3 结算联动)
 *
 * <p>校验三条: 驳回不打款不联动结算; 通过时按退款时点结算状态分流
 * (待结算撤销 / 已结算生成反向单 / 无单不动作); 结算联动失败不影响已完成的 C 端退款。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("平台介入裁决与退款结算联动")
class RefundServicePlatformAuditTest {

    @Mock
    private OrderDomain orderDomain;
    @Mock
    private RefundDomain refundDomain;
    @Mock
    private PayApi balancePayApi;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private QueryService queryService;
    @Mock
    private SettleDomain settleDomain;
    @Mock
    private RefundRepository refundRepository;

    private RefundServiceImpl service() {
        return new RefundServiceImpl(orderDomain, refundDomain, balancePayApi, localMessageApi,
                queryService, settleDomain, refundRepository);
    }

    @Test
    @DisplayName("平台驳回: 只改售后状态, 不打款、不联动结算")
    void platformRejectShouldNotPayNorSettle() {
        service().platformAudit(9L, false, "举证不足");

        verify(refundDomain).platformReject(9L, "举证不足");
        verifyNoInteractions(balancePayApi, settleDomain, orderDomain);
        verify(refundDomain, never()).platformPass(anyLong(), anyString());
    }

    @Test
    @DisplayName("平台通过 + 待结算: 撤销待结算行, 不生成反向单")
    void platformPassOnWaitSettleShouldRevokeWaitSettle() {
        RefundDTO refund = refund();
        when(refundDomain.platformPass(9L, "支持买家")).thenReturn(passRes(refund));
        when(balancePayApi.sellAfterRefund(any(SellAfterRefundReq.class))).thenReturn(refundRes("T-1"));
        RefundSettleStateVO state = new RefundSettleStateVO();
        state.setState(RefundSettleStateEnum.WAIT_SETTLE);
        state.setWaitSettleId(1234L);
        when(settleDomain.queryRefundSettleState("ORD-1", 100L)).thenReturn(state);

        service().platformAudit(9L, true, "支持买家");

        verify(settleDomain).revokeWaitSettle("ORD-1", 100L);
        verify(settleDomain, never()).createReverseSettle(any());
        // 渠道商按毛利返还, 服务费不退
        ArgumentCaptor<SellAfterRefundReq> req = ArgumentCaptor.forClass(SellAfterRefundReq.class);
        verify(balancePayApi).sellAfterRefund(req.capture());
        assertEquals(0, req.getValue().getMarginAmount().getAmount().compareTo(new java.math.BigDecimal("2.00")));
        assertEquals(0, req.getValue().getServiceAmount().getAmount().compareTo(new java.math.BigDecimal("1.00")));
        verify(refundDomain).sellAfterRefundNotify(9L, 77L, "T-1");
        verify(orderDomain).orderRefundUpdateState(eq("ORD-1"), any());
    }

    @Test
    @DisplayName("平台通过 + 已结算: 生成次日反向结算单并带原结算单ID")
    void platformPassOnSettledShouldCreateReverseSettle() {
        RefundDTO refund = refund();
        when(refundDomain.platformPass(9L, "支持买家")).thenReturn(passRes(refund));
        when(balancePayApi.sellAfterRefund(any(SellAfterRefundReq.class))).thenReturn(refundRes("T-2"));
        RefundSettleStateVO state = new RefundSettleStateVO();
        state.setState(RefundSettleStateEnum.SETTLED);
        state.setSettleRecordId(88L);
        when(settleDomain.queryRefundSettleState("ORD-1", 100L)).thenReturn(state);

        service().platformAudit(9L, true, "支持买家");

        ArgumentCaptor<ReverseSettleCommand> cmd = ArgumentCaptor.forClass(ReverseSettleCommand.class);
        verify(settleDomain).createReverseSettle(cmd.capture());
        assertEquals("ORD-1", cmd.getValue().getOrderNo());
        assertEquals(55L, cmd.getValue().getSupplierId());
        assertEquals(100L, cmd.getValue().getSkuId());
        assertEquals(9L, cmd.getValue().getRefundId());
        assertEquals(88L, cmd.getValue().getSourceSettleRecordId());
        assertEquals(0, cmd.getValue().getReverseAmount().getAmount().compareTo(new java.math.BigDecimal("5.00")));
        verify(settleDomain, never()).revokeWaitSettle(anyString(), anyLong());
    }

    @Test
    @DisplayName("无结算单: 不撤销也不建反向单")
    void noSettleOrderShouldDoNothing() {
        RefundDTO refund = refund();
        when(refundDomain.platformPass(9L, "支持买家")).thenReturn(passRes(refund));
        when(balancePayApi.sellAfterRefund(any(SellAfterRefundReq.class))).thenReturn(refundRes("T-3"));
        when(settleDomain.queryRefundSettleState("ORD-1", 100L)).thenReturn(null);

        service().platformAudit(9L, true, "支持买家");

        verify(settleDomain, never()).revokeWaitSettle(anyString(), anyLong());
        verify(settleDomain, never()).createReverseSettle(any());
    }

    @Test
    @DisplayName("结算联动抛错: 不阻断已完成的 C 端退款与状态事件")
    void settleLinkFailureShouldNotBreakRefund() {
        RefundDTO refund = refund();
        when(refundDomain.platformPass(9L, "支持买家")).thenReturn(passRes(refund));
        when(balancePayApi.sellAfterRefund(any(SellAfterRefundReq.class))).thenReturn(refundRes("T-4"));
        when(settleDomain.queryRefundSettleState("ORD-1", 100L)).thenThrow(new IllegalStateException("结算库不可用"));

        assertDoesNotThrow(() -> service().platformAudit(9L, true, "支持买家"));

        verify(refundDomain).sellAfterRefundNotify(9L, 77L, "T-4");
        verify(orderDomain).orderRefundUpdateState(eq("ORD-1"), any());
    }

    @Test
    @DisplayName("已结算但反向金额非法: 跳过反向结算, 留待补偿重放")
    void invalidReverseAmountShouldSkipReverseSettle() {
        RefundDTO refund = refund();
        refund.getItem().get(0).setSupplierReverseAmount(Money.of("0.00"));
        when(refundDomain.platformPass(9L, "支持买家")).thenReturn(passRes(refund));
        when(balancePayApi.sellAfterRefund(any(SellAfterRefundReq.class))).thenReturn(refundRes("T-5"));
        RefundSettleStateVO state = new RefundSettleStateVO();
        state.setState(RefundSettleStateEnum.SETTLED);
        state.setSettleRecordId(88L);
        when(settleDomain.queryRefundSettleState("ORD-1", 100L)).thenReturn(state);

        service().platformAudit(9L, true, "支持买家");

        verify(settleDomain, never()).createReverseSettle(any());
    }

    @Test
    @DisplayName("打款返回警告: 抛错, 不进入结算联动")
    void payWarnShouldAbortBeforeSettleLink() {
        RefundDTO refund = refund();
        when(refundDomain.platformPass(9L, "支持买家")).thenReturn(passRes(refund));
        MemberRefundRes warn = new MemberRefundRes();
        warn.setRefundWarnMsg("账户余额不足");
        when(balancePayApi.sellAfterRefund(any(SellAfterRefundReq.class))).thenReturn(warn);

        assertThrows(RuntimeException.class, () -> service().platformAudit(9L, true, "支持买家"));
        verifyNoInteractions(settleDomain);
    }

    private RefundDTO refund() {
        RefundDTO refund = new RefundDTO();
        refund.setId(9L);
        refund.setCode("RF-9");
        refund.setOrderNo("ORD-1");
        refund.setChannelId(77L);
        refund.setSupplierId(55L);
        refund.setRefundState(RefundEnum.State.PLATFORM_ING);
        refund.setRefundAmount(Money.of("10.00"));
        refund.setServiceAmount(Money.of("1.00"));
        refund.setChannelMarginAmount(Money.of("2.00"));
        RefundItemVO item = new RefundItemVO();
        item.setSkuOrderNo("SKUO-1");
        item.setSpuId(200L);
        item.setSkuId(100L);
        item.setCount(2);
        item.setSupplierReverseAmount(Money.of("5.00"));
        refund.setItem(List.of(item));
        return refund;
    }

    private RefundAuditRes passRes(RefundDTO refund) {
        return new RefundAuditRes(true, List.of("SKUO-1"), refund, RefundEnum.State.MONEY_ING);
    }

    private MemberRefundRes refundRes(String thirdTradeNo) {
        MemberRefundRes res = new MemberRefundRes();
        res.setThirdTradeNo(thirdTradeNo);
        return res;
    }
}
