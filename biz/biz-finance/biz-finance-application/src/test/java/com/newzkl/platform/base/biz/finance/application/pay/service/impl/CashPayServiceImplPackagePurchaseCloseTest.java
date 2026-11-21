package com.newzkl.platform.base.biz.finance.application.pay.service.impl;

import com.newzkl.platform.base.biz.finance.application.purse.service.BlockchainPackageService;
import com.newzkl.platform.base.biz.finance.application.purse.service.ComputingRechargeService;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.application.purse.service.ServicePackagePurchaseService;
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
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 套餐购买记录关闭释放测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("套餐购买记录关闭释放")
class CashPayServiceImplPackagePurchaseCloseTest {

    private static final String TRADE_NO = "T1";

    private static final String ORDER_NO = "PN-1";

    private static final Long ACCOUNT_ID = 90001L;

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

    private MockedStatic<SecurityUtils> securityUtils;

    private CashPayServiceImpl cashPayService;

    @BeforeEach
    void setUp() {
        cashPayService = new CashPayServiceImpl(orderPayService, accountPurseService, accountPurseConfigDomain,
                dictApi, goodsSeatService, blockchainPackageService, computingRechargeService,
                servicePackagePurchaseService, packagePurchaseRecordDomain, notifyApi, courseApi, accountApi,
                storeApi, orderApi);
        securityUtils = mockStatic(SecurityUtils.class);
        securityUtils.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.PLATFORM);
        securityUtils.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
    }

    @AfterEach
    void tearDown() {
        securityUtils.close();
    }

    @Test
    @DisplayName("主动关闭按支付单号释放限购预占")
    void shouldCloseRecordOnActiveClose() {
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(ORDER_NO));
        when(orderPayService.closePending(TRADE_NO)).thenReturn(true);

        cashPayService.closePayment(TRADE_NO);

        verify(packagePurchaseRecordDomain).close(ORDER_NO);
    }

    @Test
    @DisplayName("非套餐支付单关闭不报错")
    void shouldTolerateNonPackageClose() {
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment("ORDER-1"));
        when(orderPayService.closePending(TRADE_NO)).thenReturn(true);

        assertDoesNotThrow(() -> cashPayService.closePayment(TRADE_NO));
        verify(packagePurchaseRecordDomain).close("ORDER-1");
    }

    private TradeOrderInfoRes payment(String orderNo) {
        TradeOrderInfoRes payment = new TradeOrderInfoRes();
        payment.setTradeNo(TRADE_NO);
        payment.setOrderNo(orderNo);
        payment.setAccountId(ACCOUNT_ID);
        payment.setPayState(PaymentEnum.PayState.PENDING);
        return payment;
    }
}
