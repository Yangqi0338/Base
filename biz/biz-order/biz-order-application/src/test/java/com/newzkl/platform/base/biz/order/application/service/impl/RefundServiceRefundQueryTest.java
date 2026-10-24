package com.newzkl.platform.base.biz.order.application.service.impl;

import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.RefundDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.res.RefundAuditRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundItemVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.MemberRefundRes;
import com.newzkl.platform.base.common.ddd.facade.SellAfterRefundQueryReq;
import com.newzkl.platform.base.common.ddd.facade.SellAfterRefundReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 售后退款汇付异步结果处理测试
 *
 * <p>汇付受理为处理中时售后只记录三方退款单号并保持退款中; 只有退款确认成功才推进
 * 售后完成(打款通知/结算联动/订单收敛)</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("售后退款汇付异步结果处理")
class RefundServiceRefundQueryTest {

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
    @DisplayName("C 端打款处理中: 只落三方退款单号, 不推进售后完成")
    void memberRefundProcessingShouldOnlyRecordThirdTradeNo() {
        RefundDTO refund = refund();
        when(balancePayApi.sellAfterRefund(any(SellAfterRefundReq.class)))
                .thenReturn(refundRes(HuifuEnum.HuiFuResState.P, "HF-1", null));

        service().doRefundPassForMemberAndSelection(passRes(refund));

        ArgumentCaptor<RefundDTO> edit = ArgumentCaptor.forClass(RefundDTO.class);
        verify(refundRepository).refundUpdate(edit.capture());
        assertEquals(9L, edit.getValue().getId());
        assertEquals("HF-1", edit.getValue().getOutRefundId());
        verify(refundDomain, never()).sellAfterRefundNotify(anyLong(), any(), any());
        verifyNoInteractions(orderDomain, settleDomain);
    }

    @Test
    @DisplayName("C 端打款同步成功: 售后完成并联动结算与订单收敛")
    void memberRefundSuccessShouldCompleteRefund() {
        RefundDTO refund = refund();
        when(balancePayApi.sellAfterRefund(any(SellAfterRefundReq.class)))
                .thenReturn(refundRes(HuifuEnum.HuiFuResState.S, "T-1", null));

        service().doRefundPassForMemberAndSelection(passRes(refund));

        verify(refundDomain).sellAfterRefundNotify(9L, 77L, "T-1");
        verify(orderDomain).orderRefundUpdateState(eq("ORD-1"), any());
        verify(refundRepository, never()).refundUpdate(any());
    }

    @Test
    @DisplayName("查询到退款成功: 推进售后完成")
    void refundQuerySuccessShouldCompleteRefund() {
        when(refundRepository.refund(9L)).thenReturn(moneyIngRefund());
        when(balancePayApi.sellAfterRefundQuery(any(SellAfterRefundQueryReq.class)))
                .thenReturn(refundRes(HuifuEnum.HuiFuResState.S, "HF-1", null));

        service().refundQuery(9L);

        verify(refundDomain).sellAfterRefundNotify(9L, 77L, "HF-1");
        verify(orderDomain).orderRefundUpdateState(eq("ORD-1"), any());
    }

    @Test
    @DisplayName("查询仍处理中或失败: 保持退款中, 不做收尾")
    void refundQueryPendingOrFailShouldDoNothing() {
        when(refundRepository.refund(9L)).thenReturn(moneyIngRefund());
        when(balancePayApi.sellAfterRefundQuery(any(SellAfterRefundQueryReq.class)))
                .thenReturn(refundRes(HuifuEnum.HuiFuResState.P, "HF-1", null),
                        refundRes(HuifuEnum.HuiFuResState.F, "HF-1", "退款失败"));

        service().refundQuery(9L);
        service().refundQuery(9L);

        verify(refundDomain, never()).sellAfterRefundNotify(anyLong(), any(), any());
        verifyNoInteractions(orderDomain, settleDomain);
    }

    @Test
    @DisplayName("缺少三方退款单号: 不发起查询")
    void refundQueryWithoutThirdTradeNoShouldSkip() {
        RefundDTO refund = refund();
        refund.setRefundState(RefundEnum.State.MONEY_ING);
        when(refundRepository.refund(9L)).thenReturn(refund);

        service().refundQuery(9L);

        verifyNoInteractions(balancePayApi, orderDomain, settleDomain);
    }

    @Test
    @DisplayName("售后不在退款中: 不发起查询")
    void refundQueryShouldSkipNonMoneyIngRefund() {
        RefundDTO refund = refund();
        refund.setRefundState(RefundEnum.State.SUCCESS);
        refund.setOutRefundId("HF-1");
        when(refundRepository.refund(9L)).thenReturn(refund);

        service().refundQuery(9L);

        verifyNoInteractions(balancePayApi, orderDomain, settleDomain);
    }

    private RefundDTO moneyIngRefund() {
        RefundDTO refund = refund();
        refund.setRefundState(RefundEnum.State.MONEY_ING);
        refund.setOutRefundId("HF-1");
        return refund;
    }

    private RefundDTO refund() {
        RefundDTO refund = new RefundDTO();
        refund.setId(9L);
        refund.setCode("RF-9");
        refund.setOrderNo("ORD-1");
        refund.setChannelId(77L);
        refund.setSupplierId(55L);
        refund.setRefundState(RefundEnum.State.MONEY_ING);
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

    private MemberRefundRes refundRes(HuifuEnum.HuiFuResState state, String thirdTradeNo, String warnMsg) {
        MemberRefundRes res = new MemberRefundRes();
        res.setRefundState(state);
        res.setThirdTradeNo(thirdTradeNo);
        res.setRefundWarnMsg(warnMsg);
        return res;
    }
}
