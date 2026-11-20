package com.newzkl.platform.base.biz.finance.application.pay.service.impl;

import cn.hutool.json.JSONUtil;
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
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.ServicePackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.ServicePackagePurchaseReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.facade.BalancePayResult;
import com.newzkl.platform.base.common.ddd.facade.PayBaseResult;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 服务套餐支付编排测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("服务套餐支付编排")
class CashPayServiceImplServicePackageTest {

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
    private NotifyApi notifyApi;
    @Mock
    private CourseApi courseApi;
    @Mock
    private AccountApi accountApi;
    @Mock
    private StoreApi storeApi;
    @Mock
    private OrderApi orderApi;

    @InjectMocks
    private CashPayServiceImpl cashPayService;

    private MockedStatic<HuiFuMethod> huiFuMethod;

    private MockedStatic<RedisUtil> redisUtil;

    @BeforeEach
    void setUp() {
        huiFuMethod = mockStatic(HuiFuMethod.class);
        huiFuMethod.when(() -> HuiFuMethod.decorateAmount(Money.of(100L))).thenReturn("1.00");
        redisUtil = mockStatic(RedisUtil.class);
    }

    @AfterEach
    void tearDown() {
        huiFuMethod.close();
        redisUtil.close();
    }

    @Test
    @DisplayName("购买入口委托权益购买服务")
    void shouldDelegatePurchase() {
        ServicePackagePurchaseReq req = new ServicePackagePurchaseReq();
        req.setSupplierId(100L);
        req.setPackageId(1L);
        req.setPayType(PaymentEnum.PayType.MARKETING);
        when(servicePackagePurchaseService.purchase(req)).thenReturn(null);

        PayBaseResult result = cashPayService.supplierPurchaseServicePackage(req);

        assertTrue(result instanceof BalancePayResult);
        assertTrue(((BalancePayResult) result).isPayState());
        verify(servicePackagePurchaseService).purchase(req);
    }

    @Test
    @DisplayName("支付回调分流到服务套餐激活")
    void shouldActivateOnCallback() {
        ServicePackageOrderInfo orderInfo = new ServicePackageOrderInfo();
        orderInfo.setPackageId(1L);
        orderInfo.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        orderInfo.setClient(AccountEnum.Client.SUPPLIER);

        TradeOrderInfoRes tradeOrder = new TradeOrderInfoRes();
        tradeOrder.setTradeNo("T1");
        tradeOrder.setAccountId(100L);
        tradeOrder.setConsumeType(EarningsEnum.ConsumeType.SERVICE_PACKAGE);
        tradeOrder.setPayAmount(Money.of(100L));
        tradeOrder.setOrderInfo(JSONUtil.toJsonStr(orderInfo));
        when(orderPayService.alterPayState("T1", null)).thenReturn(true);
        when(orderPayService.tradeOrderQuery("T1")).thenReturn(tradeOrder);

        cashPayService.alterPayState("T1", null, "1.00");

        verify(servicePackagePurchaseService).activateFromPay(tradeOrder);
    }
}
