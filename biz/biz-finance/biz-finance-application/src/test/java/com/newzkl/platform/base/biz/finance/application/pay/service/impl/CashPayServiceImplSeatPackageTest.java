package com.newzkl.platform.base.biz.finance.application.pay.service.impl;

import cn.hutool.json.JSONUtil;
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
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.GoodsSeatOrderInfo;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 商品席位套餐支付回调与入口锁测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("商品席位套餐回调与并发锁")
class CashPayServiceImplSeatPackageTest {

    private static final String TRADE_NO = "T20261113001";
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

    private CashPayServiceImpl cashPayService;

    private MockedStatic<HuiFuMethod> huiFuMethod;

    private MockedStatic<RedisUtil> redisUtil;

    @BeforeEach
    void setUp() {
        cashPayService = new CashPayServiceImpl(orderPayService, accountPurseService, accountPurseConfigDomain,
                dictApi, goodsSeatService, blockchainPackageService, computingRechargeService,
                servicePackagePurchaseService, packagePurchaseRecordDomain, notifyApi, courseApi, accountApi,
                storeApi, orderApi);
        huiFuMethod = mockStatic(HuiFuMethod.class);
        huiFuMethod.when(() -> HuiFuMethod.decorateAmount(Money.of(1000L))).thenReturn("10.00");
        redisUtil = mockStatic(RedisUtil.class);
    }

    @AfterEach
    void tearDown() {
        huiFuMethod.close();
        redisUtil.close();
    }

    @Test
    @DisplayName("套餐订单回调: 按快照入账, 不走自定义加位")
    void packageCallbackShouldUseSnapshot() {
        GoodsSeatOrderInfo seatInfo = new GoodsSeatOrderInfo();
        seatInfo.setSeatPackageName("基础席位");
        seatInfo.setPurchasePrice(Money.of(1000L));
        seatInfo.setPurchaseNum(7);
        seatInfo.setPackageId(9L);
        seatInfo.setBaseQuota(5L);
        seatInfo.setGiftQuota(2L);
        when(orderPayService.alterPayState(TRADE_NO, "HF1")).thenReturn(true);
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(tradeOrder(seatInfo));

        cashPayService.alterPayState(TRADE_NO, "HF1", "10.00");

        verify(goodsSeatService).addSeatPackageQuota(eq(ACCOUNT_ID), eq(AccountEnum.Identity.SUPPLIER),
                eq(seatInfo), eq(TRADE_NO));
        verify(goodsSeatService, never()).channelPurchaseGoodsSeat(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("自定义订单回调: 仍走 purchaseNum 加位")
    void customCallbackShouldUsePurchaseNum() {
        GoodsSeatOrderInfo seatInfo = new GoodsSeatOrderInfo();
        seatInfo.setSeatPackageName("自定义套餐");
        seatInfo.setPurchaseNum(3);
        when(orderPayService.alterPayState(TRADE_NO, "HF1")).thenReturn(true);
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(tradeOrder(seatInfo));

        cashPayService.alterPayState(TRADE_NO, "HF1", "10.00");

        verify(goodsSeatService).channelPurchaseGoodsSeat(ACCOUNT_ID, 3, Money.of(1000L),
                PaymentEnum.PayType.WX, AccountEnum.Identity.SUPPLIER, TRADE_NO);
        verify(goodsSeatService, never()).addSeatPackageQuota(any(), any(), any(), any());
    }

    @Test
    @DisplayName("重复回调: 不重复入账")
    void duplicateCallbackShouldNotAddAgain() {
        when(orderPayService.alterPayState(TRADE_NO, "HF1")).thenReturn(false);

        cashPayService.alterPayState(TRADE_NO, "HF1", "10.00");

        verify(goodsSeatService, never()).addSeatPackageQuota(any(), any(), any(), any());
        verify(goodsSeatService, never()).channelPurchaseGoodsSeat(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("两个购买入口按账号加锁")
    void purchaseEntriesShouldBeLocked() throws NoSuchMethodException {
        Method supplier = CashPayServiceImpl.class.getMethod("supplierPurchaseGoodsSeat",
                SupplierPurchaseGoodsSeatReq.class);
        Method channel = CashPayServiceImpl.class.getMethod("channelPurchaseGoodsSeat",
                ChannelPurchaseGoodsSeatReq.class);

        DistributedLock supplierLock = supplier.getAnnotation(DistributedLock.class);
        DistributedLock channelLock = channel.getAnnotation(DistributedLock.class);
        assertNotNull(supplierLock);
        assertNotNull(channelLock);
        assertEquals("'goodsSeat:purchase:' + #req.supplierId", supplierLock.key());
        assertEquals("'goodsSeat:purchase:' + #req.channelId", channelLock.key());
    }

    /**
     * 构造商品位支付单回查结果
     *
     * @param seatInfo 订单快照
     * @return 支付单信息
     */
    private TradeOrderInfoRes tradeOrder(GoodsSeatOrderInfo seatInfo) {
        TradeOrderInfoRes tradeOrder = new TradeOrderInfoRes();
        tradeOrder.setTradeNo(TRADE_NO);
        tradeOrder.setAccountId(ACCOUNT_ID);
        tradeOrder.setIdentity(AccountEnum.Identity.SUPPLIER);
        tradeOrder.setPayAmount(Money.of(1000L));
        tradeOrder.setPayType(PaymentEnum.PayType.WX);
        tradeOrder.setConsumeType(EarningsEnum.ConsumeType.GOODS_SEAT);
        tradeOrder.setOrderInfo(JSONUtil.toJsonStr(seatInfo));
        return tradeOrder;
    }
}
