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
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentCredentialVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import cn.hutool.json.JSONUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code CashPayServiceImpl.repay} 支付凭证回放测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器、不连 DB、不打三方。锁定三处行为:
 * ① 回放按 {@code tradeType} 二选一下发 —— 小程序给 {@code payInfo}, 扫码给 {@code qrCode},
 * 另一字段留空, 与首次返回同形;
 * ② 回放结果必须显式置 {@code respState=YES}, 否则 {@code isSuccess()} 为 false;
 * ③ 回放路径零三方调用、零状态写入 —— 不调 {@code resetPayPending}, 不续命超时窗口。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("支付单凭证回放")
class CashPayServiceImplRepayTest {

    private static final String TRADE_NO = "T20261028001";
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
    @DisplayName("小程序单回放: 只下发 payInfo, qrCode 为 null, 结果置成功")
    void replayMiniAppCredential() {
        PaymentCredentialVO credential = credential(HuifuEnum.HuiFuTradeType.T_MINIAPP,
                "{\"package\":\"prepay_id=wx123\"}", null);
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.WX,
                PaymentEnum.PayState.PENDING, JSONUtil.toJsonStr(credential), LocalDateTime.now().plusMinutes(10)));

        HuiFuPayRes res = cashPayService.repay(TRADE_NO);

        assertEquals(TRADE_NO, res.getTradeNo());
        assertEquals("{\"package\":\"prepay_id=wx123\"}", res.getPayInfo());
        assertNull(res.getQrCode());
        assertEquals(HuifuEnum.HuiFuTradeType.T_MINIAPP, res.getTradeType());
        assertTrue(res.isSuccess(), "回放结果必须显式置 respState=YES, 否则前端按失败处理");
    }

    @Test
    @DisplayName("微信网页单回放: 只下发 qrCode, payInfo 为 null")
    void replayWxWebCredential() {
        PaymentCredentialVO credential = credential(HuifuEnum.HuiFuTradeType.T_NATIVE,
                null, "weixin://wxpay/bizpayurl?pr=abc");
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.WX_WEB,
                PaymentEnum.PayState.PENDING, JSONUtil.toJsonStr(credential), LocalDateTime.now().plusMinutes(10)));

        HuiFuPayRes res = cashPayService.repay(TRADE_NO);

        assertEquals("weixin://wxpay/bizpayurl?pr=abc", res.getQrCode());
        assertNull(res.getPayInfo());
        assertTrue(res.isSuccess());
    }

    @Test
    @DisplayName("支付宝单回放: 只下发 qrCode, tradeType 为 A_NATIVE")
    void replayAlipayCredential() {
        PaymentCredentialVO credential = credential(HuifuEnum.HuiFuTradeType.A_NATIVE,
                null, "https://qr.alipay.com/bax01");
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.ALIPAY,
                PaymentEnum.PayState.PENDING, JSONUtil.toJsonStr(credential), LocalDateTime.now().plusMinutes(10)));

        HuiFuPayRes res = cashPayService.repay(TRADE_NO);

        assertEquals("https://qr.alipay.com/bax01", res.getQrCode());
        assertNull(res.getPayInfo());
        assertEquals(HuifuEnum.HuiFuTradeType.A_NATIVE, res.getTradeType());
    }

    @Test
    @DisplayName("回放零状态写入: 不调 resetPayPending, 不续命超时窗口")
    void replayShouldNotTouchPayState() {
        PaymentCredentialVO credential = credential(HuifuEnum.HuiFuTradeType.A_NATIVE,
                null, "https://qr.alipay.com/bax01");
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.ALIPAY,
                PaymentEnum.PayState.PENDING, JSONUtil.toJsonStr(credential), LocalDateTime.now().plusMinutes(10)));

        cashPayService.repay(TRADE_NO);

        verify(orderPayService, never()).resetPayPending(anyString());
        verify(orderPayService, never()).resetPayInfo(anyString(), anyString());
        verify(orderPayService, never()).resetTripartiteTradeNo(anyString(), anyString());
    }

    @Test
    @DisplayName("已过 cancel_time: 仍正常回放")
    void replayAfterCancelTime() {
        PaymentCredentialVO credential = credential(HuifuEnum.HuiFuTradeType.A_NATIVE,
                null, "https://qr.alipay.com/bax01");
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.ALIPAY,
                PaymentEnum.PayState.PENDING, JSONUtil.toJsonStr(credential), LocalDateTime.now().minusMinutes(1)));

        HuiFuPayRes res = cashPayService.repay(TRADE_NO);

        assertEquals("https://qr.alipay.com/bax01", res.getQrCode());
    }

    @Test
    @DisplayName("cancel_time 为 null: 仍正常回放")
    void replayWhenCancelTimeNull() {
        PaymentCredentialVO credential = credential(HuifuEnum.HuiFuTradeType.A_NATIVE,
                null, "https://qr.alipay.com/bax01");
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.ALIPAY,
                PaymentEnum.PayState.PENDING, JSONUtil.toJsonStr(credential), null));

        HuiFuPayRes res = cashPayService.repay(TRADE_NO);

        assertEquals("https://qr.alipay.com/bax01", res.getQrCode());
    }

    @Test
    @DisplayName("存量单凭证为 null: 拒绝并提示重新下单")
    void rejectNullCredential() {
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.WX,
                PaymentEnum.PayState.PENDING, null, LocalDateTime.now().plusMinutes(10)));

        BusinessException ex = assertThrows(BusinessException.class, () -> cashPayService.repay(TRADE_NO));

        assertEquals("支付凭证已失效, 请重新下单", ex.getMessage());
    }

    @Test
    @DisplayName("已关闭支付单: 拒绝回放, 避免资金落到已终态业务单")
    void rejectClosedPayment() {
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.ALIPAY,
                PaymentEnum.PayState.CLOSED, "{}", LocalDateTime.now().plusMinutes(10)));

        BusinessException ex = assertThrows(BusinessException.class, () -> cashPayService.repay(TRADE_NO));

        assertEquals("支付单已关闭, 不能重新发起, 请重新下单", ex.getMessage());
    }

    @Test
    @DisplayName("已成功支付单: 拒绝回放")
    void rejectSuccessPayment() {
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.ALIPAY,
                PaymentEnum.PayState.SUCCESS, "{}", LocalDateTime.now().plusMinutes(10)));

        BusinessException ex = assertThrows(BusinessException.class, () -> cashPayService.repay(TRADE_NO));

        assertEquals("支付单已支付成功, 不能重新发起", ex.getMessage());
    }

    @Test
    @DisplayName("非三方支付方式: 余额类支付单无凭证可回放")
    void rejectNonTripartitePayType() {
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment(PaymentEnum.PayType.PURCHASE,
                PaymentEnum.PayState.PENDING, "{}", LocalDateTime.now().plusMinutes(10)));

        BusinessException ex = assertThrows(BusinessException.class, () -> cashPayService.repay(TRADE_NO));

        // 既有写法走 ErrorCode 重载, 文案按模板拼成「参数异常:...」, 本次不改
        assertTrue(ex.getMessage().contains("仅支持微信/微信网页/支付宝支付单重新发起"));
    }

    @Test
    @DisplayName("非本人支付单: 拒绝回放")
    void rejectNotOwner() {
        securityUtils.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.MEMBER);
        securityUtils.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID + 1);
        TradeOrderInfoRes payment = payment(PaymentEnum.PayType.ALIPAY,
                PaymentEnum.PayState.PENDING, "{}", LocalDateTime.now().plusMinutes(10));
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment);

        BusinessException ex = assertThrows(BusinessException.class, () -> cashPayService.repay(TRADE_NO));

        assertFalse(ex.getMessage() == null || ex.getMessage().isBlank());
    }

    @Test
    @DisplayName("回放金额与单号取支付单当前值, 保证前端轮询键一致")
    void replayShouldEchoPaymentIdentity() {
        PaymentCredentialVO credential = credential(HuifuEnum.HuiFuTradeType.T_MINIAPP, "{}", null);
        TradeOrderInfoRes payment = payment(PaymentEnum.PayType.WX, PaymentEnum.PayState.PENDING,
                JSONUtil.toJsonStr(credential), LocalDateTime.now().plusMinutes(10));
        payment.setPayAmount(Money.of("12.34"));
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(payment);

        HuiFuPayRes res = cashPayService.repay(TRADE_NO);

        assertEquals(TRADE_NO, res.getTradeNo());
        assertNotNull(res.getTradeAmount());
        assertEquals(12.34D, res.getTradeAmount());
        assertNotNull(res.getReqDate());
    }

    private PaymentCredentialVO credential(HuifuEnum.HuiFuTradeType tradeType, String payInfo, String qrCode) {
        PaymentCredentialVO credential = new PaymentCredentialVO();
        credential.setTradeType(tradeType);
        credential.setPayInfo(payInfo);
        credential.setQrCode(qrCode);
        credential.setTripartiteNo("HF001");
        credential.setTradeAmount(12.34D);
        credential.setVoucherAt(LocalDateTime.now());
        return credential;
    }

    private TradeOrderInfoRes payment(PaymentEnum.PayType payType, PaymentEnum.PayState payState,
                                      String payInfo, LocalDateTime cancelTime) {
        TradeOrderInfoRes payment = new TradeOrderInfoRes();
        payment.setTradeNo(TRADE_NO);
        payment.setOrderNo("ORD001");
        payment.setAccountId(ACCOUNT_ID);
        payment.setAccountName("测试账号");
        payment.setIdentity(AccountEnum.Identity.MEMBER);
        payment.setPayType(payType);
        payment.setPayState(payState);
        payment.setPayAmount(Money.of("12.34"));
        payment.setGoodsAmount(Money.of("12.34"));
        payment.setConsumeType(EarningsEnum.ConsumeType.RECHARGE);
        payment.setTripartiteTradeNo("HF001");
        payment.setPayInfo(payInfo);
        payment.setCreateTime(LocalDateTime.now().minusMinutes(5));
        payment.setCancelTime(cancelTime);
        return payment;
    }
}
