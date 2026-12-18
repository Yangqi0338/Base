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
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.common.core.model.money.Money;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 组合支付 (CCI+余额) 支付回调与超时关单测试 (slug24 plans/07)
 *
 * <p>直接扣方案: 扣款在支付发起时已直接出账, 回调不再动账只推进订单;
 * 超时关单成功后按业务单号返还扣款(幂等), 返还失败不影响关单</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("组合支付回调与超时关单返还")
class CashPayServiceImplComboPayTest {

    /** 支付单号 */
    private static final String TRADE_NO = "T202611250000001";

    /** 订单号 (支付单业务单号, 组合支付扣款流水 bizNo) */
    private static final String ORDER_NO = "O202611250000000009";

    /** 订单主键 */
    private static final Long ORDER_ID = 9001L;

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

    private MockedStatic<RedisUtil> redisUtil;

    @BeforeEach
    void setUp() {
        cashPayService = new CashPayServiceImpl(orderPayService, accountPurseService, accountPurseConfigDomain,
                dictApi, goodsSeatService, blockchainPackageService, computingRechargeService,
                servicePackagePurchaseService, packagePurchaseRecordDomain, notifyApi, courseApi, accountApi,
                storeApi, orderApi);
        // 回调链路落支付状态缓存, 测试环境无 Redis, mock 静态工具
        redisUtil = mockStatic(RedisUtil.class);
    }

    @AfterEach
    void tearDown() {
        redisUtil.close();
    }

    @Test
    @DisplayName("GOODS 回调: 支付发起已直接扣款, 回调不再动账, 支付成功事件照常")
    void goodsCallbackShouldNotAlterPurse() {
        Money payAmount = Money.of("50.00");
        when(orderPayService.alterPayState(TRADE_NO, "HF1")).thenReturn(true);
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(goodsPayment(payAmount));
        when(orderApi.orderIdByOrderNo(ORDER_NO)).thenReturn(ORDER_ID);
        when(orderApi.orderMemberPay(ORDER_ID)).thenReturn(true);
        when(orderApi.orderChannelId(ORDER_ID)).thenReturn(5L);

        cashPayService.alterPayState(TRADE_NO, "HF1", HuiFuMethod.decorateAmount(payAmount));

        verify(accountPurseService, never()).refundByBizNo(any());
        verify(notifyApi).orderPaySuccess(eq(ORDER_ID), same(payAmount), eq(5L), any());
    }

    @Test
    @DisplayName("超时关单: 关单成功后按业务单号返还组合支付扣款")
    void timeoutCloseShouldRefund() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(pendingPayment(TRADE_NO)));
        when(orderPayService.closePending(TRADE_NO)).thenReturn(true);

        int closed = cashPayService.closeTimeoutPayments();

        assertEquals(1, closed);
        verify(accountPurseService).refundByBizNo(ORDER_NO);
    }

    @Test
    @DisplayName("超时关单: 返还失败不影响关单结果")
    void timeoutCloseRefundFailureShouldNotAffectClose() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(pendingPayment(TRADE_NO)));
        when(orderPayService.closePending(TRADE_NO)).thenReturn(true);
        doThrow(new RuntimeException("mock refund failure")).when(accountPurseService).refundByBizNo(ORDER_NO);

        int closed = cashPayService.closeTimeoutPayments();

        assertEquals(1, closed);
        verify(accountPurseService).refundByBizNo(ORDER_NO);
    }

    @Test
    @DisplayName("超时关单: 关单未命中(0 行)不返还")
    void timeoutCloseMissShouldNotRefund() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(pendingPayment(TRADE_NO)));
        when(orderPayService.closePending(TRADE_NO)).thenReturn(false);

        assertEquals(0, cashPayService.closeTimeoutPayments());
        verify(accountPurseService, never()).refundByBizNo(any());
    }

    /**
     * 构造 GOODS 消费类型支付单
     *
     * @param payAmount 支付金额
     * @return 支付单
     */
    private TradeOrderInfoRes goodsPayment(Money payAmount) {
        TradeOrderInfoRes payment = tradePayment(TRADE_NO);
        payment.setPayAmount(payAmount);
        payment.setConsumeType(EarningsEnum.ConsumeType.GOODS);
        return payment;
    }

    /**
     * 构造交易支付单
     *
     * @param tradeNo 支付单号
     * @return 支付单
     */
    private TradeOrderInfoRes tradePayment(String tradeNo) {
        TradeOrderInfoRes payment = new TradeOrderInfoRes();
        payment.setTradeNo(tradeNo);
        payment.setOrderNo(ORDER_NO);
        payment.setAccountId(2001L);
        payment.setAccountName("测试会员");
        payment.setIdentity(AccountEnum.Identity.MEMBER);
        payment.setPayType(PaymentEnum.PayType.WX);
        payment.setPayState(PaymentEnum.PayState.PENDING);
        payment.setPayTime(LocalDateTime.now());
        return payment;
    }

    /**
     * 构造待支付支付单 (超时关单扫描结果)
     *
     * @param tradeNo 支付单号
     * @return 支付单
     */
    private PaymentVO pendingPayment(String tradeNo) {
        PaymentVO payment = new PaymentVO();
        payment.setTradeNo(tradeNo);
        payment.setOrderNo(ORDER_NO);
        return payment;
    }
}
