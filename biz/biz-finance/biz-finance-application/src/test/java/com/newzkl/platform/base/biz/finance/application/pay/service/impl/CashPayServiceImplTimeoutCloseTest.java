package com.newzkl.platform.base.biz.finance.application.pay.service.impl;

import com.newzkl.platform.base.biz.finance.application.purse.service.BlockchainPackageService;
import com.newzkl.platform.base.biz.finance.application.purse.service.ComputingRechargeService;
import com.newzkl.platform.base.biz.finance.application.purse.service.ServicePackagePurchaseService;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.CourseApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.NotifyApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.OrderApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code CashPayServiceImpl.closeTimeoutPayments} 超时关单测试
 *
 * <p>关单基准是支付单落库时预写的 {@code cancel_time}。本任务只关平台支付单:
 * 到期的待支付单一律置 CLOSED, 不查汇付状态、不调汇付关单。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("支付单超时关单")
class CashPayServiceImplTimeoutCloseTest {

    @Mock
    private PaymentDomain orderPayService;

    @Mock
    private AccountPurseDomain accountPurseService;

    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;

    @Mock
    private DictApi dictApi;

    @Mock
    private GoodsSeatService goodsSeatService;

    @Mock
    private BlockchainPackageService blockchainPackageService;

    @Mock
    private ComputingRechargeService computingRechargeService;

    @Mock
    private ServicePackagePurchaseService servicePackagePurchaseService;

    @Mock
    private PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    @Mock
    private NotifyApi notifyApi;

    @Mock
    private CourseApi courseApi;

    @Mock
    private AccountApi accountApi;

    @Mock
    private StoreApi storeApi;

    @Mock
    private OrderApi orderApi;

    private CashPayServiceImpl cashPayService;

    @BeforeEach
    void setUp() {
        cashPayService = new CashPayServiceImpl(orderPayService, accountPurseService, accountPurseConfigDomain,
                dictApi, goodsSeatService, blockchainPackageService, computingRechargeService,
                servicePackagePurchaseService, packagePurchaseRecordDomain, notifyApi, courseApi, accountApi,
                storeApi, orderApi);
    }

    @Test
    @DisplayName("取消时刻已到: 直接关闭, 不查汇付")
    void closeWhenCancelTimeReached() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(payment("T001"), payment("T002")));
        when(orderPayService.closePending(any())).thenReturn(true);

        LocalDateTime before = LocalDateTime.now();
        int closed = cashPayService.closeTimeoutPayments();
        LocalDateTime after = LocalDateTime.now();

        assertEquals(2, closed);
        verify(orderPayService).closePending("T001");
        verify(orderPayService).closePending("T002");
        verify(packagePurchaseRecordDomain).close("ORD-T001");
        verify(packagePurchaseRecordDomain).close("ORD-T002");
        // 上界必须是「当前时刻」
        verify(orderPayService).listTimeoutPending(
                argThat(cancelTimeBefore -> !cancelTimeBefore.isBefore(before) && !cancelTimeBefore.isAfter(after)),
                eq(200));
    }

    @Test
    @DisplayName("关闭命中 0 行: 不计数")
    void skipWhenStateChanged() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(payment("T003")));
        when(orderPayService.closePending("T003")).thenReturn(false);

        assertEquals(0, cashPayService.closeTimeoutPayments());
        verify(orderPayService).closePending("T003");
        verify(packagePurchaseRecordDomain, never()).close(any());
    }

    @Test
    @DisplayName("无到点支付单: 空转不报错")
    void closeNothingWhenNoDuePayment() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt())).thenReturn(List.of());

        assertEquals(0, cashPayService.closeTimeoutPayments());
        verify(orderPayService, never()).closePending(any());
    }

    /**
     * 构造待支付支付单
     *
     * @param tradeNo 支付单号
     * @return 支付单
     */
    private PaymentVO payment(String tradeNo) {
        PaymentVO payment = new PaymentVO();
        payment.setTradeNo(tradeNo);
        payment.setOrderNo("ORD-" + tradeNo);
        payment.setPayState(PaymentEnum.PayState.PENDING);
        payment.setCancelTime(LocalDateTime.now().minusMinutes(1));
        return payment;
    }
}
