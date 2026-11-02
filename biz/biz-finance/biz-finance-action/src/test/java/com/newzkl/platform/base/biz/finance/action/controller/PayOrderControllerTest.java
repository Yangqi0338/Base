package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code PayOrderController} 充值入口测试
 *
 * <p>单笔充值上下限已改为从字典 {@code ORDER_CONFIG} 的 {@code rechargeMinAmount}/
 * {@code rechargeMaxAmount} 读取 (字典单位分, 缺键回退 100/10000000 分 = 1/100000 元), 故本测试 mock
 * {@link DictApi#queryOrderConfig()} 控制区间, 不再依赖 {@code FinanceProperties} 静态值。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
class PayOrderControllerTest {

    private static final Long ACCOUNT_ID = 8801L;

    private static final String ACCOUNT_NAME = "渠道商甲";

    @Mock
    private CashPayService cashPayService;

    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;

    @Mock
    private DictApi dictApi;

    @InjectMocks
    private PayOrderController payOrderController;

    /**
     * 本轮读取到的订单配置, 供个别用例改写后再触发校验
     */
    private final AtomicReference<OrderConfigVO> orderConfigRef = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, ACCOUNT_ID.toString());
        SecurityContextHolder.set(TokenConstants.DETAILS_USERNAME, ACCOUNT_NAME);
        SecurityContextHolder.set(TokenConstants.DETAILS_IDENTITY,
                AccountEnum.Identity.CHANNEL.getCode().toString());
        // 默认区间 1~100000 元 = 100~10000000 分, 与旧 FinanceProperties 默认一致
        orderConfigRef.set(orderConfig(100L, 10_000_000L));
        when(dictApi.queryOrderConfig()).thenAnswer(invocation -> orderConfigRef.get());
    }

    @AfterEach
    void clearLoginState() {
        SecurityContextHolder.remove();
    }

    @Test
    @DisplayName("渠道商充值: 金额低于配置阈值直接抛业务异常, 不拉起三方支付")
    void channelRechargeShouldRejectAmountBelowThreshold() {
        // 阈值 10000 分 = 100 元, 路径金额单位为元
        when(accountPurseConfigDomain.defaultChannelConfig()).thenReturn(channelConfig(10000));

        BusinessException ex = assertThrows(BusinessException.class, () -> payOrderController.channelRecharge(BigDecimal.valueOf(99), PaymentEnum.PayType.WX));

        assertTrue(ex.equalsCode(FinanceErrorCode.LESS_THAN_MINIMUM_RECHARGE_AMOUNT));
        verify(cashPayService, never()).orderPay(any());
    }

    @Test
    @DisplayName("渠道商充值: 低于单笔下限 1 元先于字典阈值拒绝, 不查配置不拉起支付")
    void channelRechargeShouldRejectAmountBelowRechargeMin() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> payOrderController.channelRecharge(new BigDecimal("0.99"), PaymentEnum.PayType.WX));

        assertTrue(ex.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        assertEquals("单笔充值金额须在1元至100000元之间", ex.getMessage());
        verify(accountPurseConfigDomain, never()).defaultChannelConfig();
        verify(cashPayService, never()).orderPay(any());
    }

    @Test
    @DisplayName("渠道商充值: 高于单笔上限 10 万元拒绝")
    void channelRechargeShouldRejectAmountAboveRechargeMax() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> payOrderController.channelRecharge(new BigDecimal("100000.01"), PaymentEnum.PayType.WX));

        assertTrue(ex.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        verify(cashPayService, never()).orderPay(any());
    }

    @Test
    @DisplayName("供应商充值: 上下限边界 1 元与 10 万元均放行")
    void supplierRechargeShouldAcceptBoundaryAmounts() {
        when(cashPayService.orderPay(any())).thenReturn(new HuiFuPayRes());

        payOrderController.supplierRecharge(new BigDecimal("1"), PaymentEnum.PayType.WX);
        payOrderController.supplierRecharge(new BigDecimal("100000"), PaymentEnum.PayType.WX);

        verify(cashPayService, times(2)).orderPay(any());
    }

    @Test
    @DisplayName("供应商充值: 超出单笔上下限拒绝, 不拉起支付")
    void supplierRechargeShouldRejectAmountOutOfRange() {
        BusinessException low = assertThrows(BusinessException.class,
                () -> payOrderController.supplierRecharge(new BigDecimal("0.5"), PaymentEnum.PayType.WX));
        BusinessException high = assertThrows(BusinessException.class,
                () -> payOrderController.supplierRecharge(new BigDecimal("100001"), PaymentEnum.PayType.WX));

        assertTrue(low.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        assertTrue(high.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        verify(cashPayService, never()).orderPay(any());
    }

    @Test
    @DisplayName("渠道商充值: 上下限取字典配置 (10000~100000 分 = 100~1000 元), 文案随配置变化")
    void channelRechargeShouldUseConfiguredRange() {
        orderConfigRef.set(orderConfig(10_000L, 100_000L));

        // 两笔均在字典阈值校验阶段被拒, 不会走到渠道主数据阈值查询
        BusinessException low = assertThrows(BusinessException.class,
                () -> payOrderController.channelRecharge(new BigDecimal("99"), PaymentEnum.PayType.WX));
        BusinessException high = assertThrows(BusinessException.class,
                () -> payOrderController.channelRecharge(new BigDecimal("1000.01"), PaymentEnum.PayType.WX));

        assertEquals("单笔充值金额须在100元至1000元之间", low.getMessage());
        assertTrue(high.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        verify(cashPayService, never()).orderPay(any());
    }

    @Test
    @DisplayName("供应商充值: 上下限取字典配置 (1000~50000 分 = 10~500 元), 边界放行")
    void supplierRechargeShouldUseConfiguredRange() {
        orderConfigRef.set(orderConfig(1_000L, 50_000L));
        when(cashPayService.orderPay(any())).thenReturn(new HuiFuPayRes());

        payOrderController.supplierRecharge(new BigDecimal("10"), PaymentEnum.PayType.WX);
        payOrderController.supplierRecharge(new BigDecimal("500"), PaymentEnum.PayType.WX);
        assertThrows(BusinessException.class,
                () -> payOrderController.supplierRecharge(new BigDecimal("9.99"), PaymentEnum.PayType.WX));
        assertThrows(BusinessException.class,
                () -> payOrderController.supplierRecharge(new BigDecimal("500.01"), PaymentEnum.PayType.WX));

        verify(cashPayService, times(2)).orderPay(any());
    }

    @Test
    @DisplayName("字典缺 recharge 字段: 回退默认 1~100000 元")
    void rechargeShouldFallbackToDefaultWhenConfigMissing() {
        orderConfigRef.set(new OrderConfigVO());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> payOrderController.supplierRecharge(new BigDecimal("0.5"), PaymentEnum.PayType.WX));

        assertEquals("单笔充值金额须在1元至100000元之间", ex.getMessage());
        verify(cashPayService, never()).orderPay(any());
    }

    @Test
    @DisplayName("渠道商充值: 达到阈值时按 RECHARGE 类型组装入参并回填登录态")
    void channelRechargeShouldBuildRechargeRequest() {
        when(accountPurseConfigDomain.defaultChannelConfig()).thenReturn(channelConfig(10000));
        when(cashPayService.orderPay(any())).thenReturn(new HuiFuPayRes());

        PlatformResult<HuiFuPayRes> result = payOrderController.channelRecharge(BigDecimal.valueOf(10000), PaymentEnum.PayType.WX);

        assertTrue(result.isSuccess());
        OrderPayReq req = captureOrderPayReq();
        assertNotNull(req.getOrderNo());
        assertEquals(EarningsEnum.ConsumeType.RECHARGE, req.getConsumeType());
        // orderAmount/payAmount 已 Money; 入参 10000 元, getCent() 取回分值
        assertEquals(1000000, req.getOrderAmount().getCent());
        assertEquals(1000000, req.getPayAmount().getCent());
        assertEquals(ACCOUNT_ID, req.getAccountId());
        assertEquals(ACCOUNT_NAME, req.getAccountName());
        assertEquals(AccountEnum.Identity.CHANNEL, req.getIdentity());
        assertEquals(PaymentEnum.PayType.WX, req.getPayType());
        assertEquals("采购金", req.getGoodsInfo());
        assertEquals("{\"level\":1}", req.getOrderInfo());
    }

    @Test
    @DisplayName("渠道商充值: 支付方式 2 映射为支付宝")
    void channelRechargeShouldMapAlipayPayMethod() {
        when(accountPurseConfigDomain.defaultChannelConfig()).thenReturn(channelConfig(0));
        when(cashPayService.orderPay(any())).thenReturn(new HuiFuPayRes());

        payOrderController.channelRecharge(BigDecimal.valueOf(500), PaymentEnum.PayType.ALIPAY);

        assertEquals(PaymentEnum.PayType.ALIPAY, captureOrderPayReq().getPayType());
    }

    @Test
    @DisplayName("供应商充值: 不校验渠道字典阈值, 按 SUPPLIER_RECHARGE 类型组装入参")
    void supplierRechargeShouldBuildSupplierRequest() {
        when(cashPayService.orderPay(any())).thenReturn(new HuiFuPayRes());

        PlatformResult<HuiFuPayRes> result = payOrderController.supplierRecharge(BigDecimal.valueOf(2000), PaymentEnum.PayType.WX);

        assertTrue(result.isSuccess());
        OrderPayReq req = captureOrderPayReq();
        assertEquals(EarningsEnum.ConsumeType.SUPPLIER_RECHARGE, req.getConsumeType());
        assertEquals("2000", req.getOrderInfo());
        assertEquals(EarningsEnum.ConsumeType.SUPPLIER_RECHARGE.getValue(), req.getGoodsInfo());
        assertEquals(ACCOUNT_ID, req.getAccountId());
        verify(accountPurseConfigDomain, never()).defaultChannelConfig();
    }

    @Test
    @DisplayName("区块链账户充值: 按 BLOCK_CHAIN_RECHARGE 类型组装入参, 不校验渠道字典阈值")
    void blockChainRechargeShouldBuildRequest() {
        when(cashPayService.orderPay(any())).thenReturn(new HuiFuPayRes());

        PlatformResult<HuiFuPayRes> result = payOrderController.blockChainRecharge(BigDecimal.valueOf(300), PaymentEnum.PayType.ALIPAY);

        assertTrue(result.isSuccess());
        OrderPayReq req = captureOrderPayReq();
        assertEquals(EarningsEnum.ConsumeType.BLOCK_CHAIN_RECHARGE, req.getConsumeType());
        assertEquals("300", req.getOrderInfo());
        assertEquals(EarningsEnum.ConsumeType.BLOCK_CHAIN_RECHARGE.getValue(), req.getGoodsInfo());
        assertEquals(ACCOUNT_ID, req.getAccountId());
        assertEquals(PaymentEnum.PayType.ALIPAY, req.getPayType());
        verify(accountPurseConfigDomain, never()).defaultChannelConfig();
    }

    @Test
    @DisplayName("区块链账户充值: 超出单笔上下限拒绝, 不拉起支付")
    void blockChainRechargeShouldRejectAmountOutOfRange() {
        BusinessException low = assertThrows(BusinessException.class,
                () -> payOrderController.blockChainRecharge(new BigDecimal("0.5"), PaymentEnum.PayType.WX));
        BusinessException high = assertThrows(BusinessException.class,
                () -> payOrderController.blockChainRecharge(new BigDecimal("100001"), PaymentEnum.PayType.WX));

        assertTrue(low.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        assertTrue(high.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        verify(cashPayService, never()).orderPay(any());
    }

    @Test
    @DisplayName("区块链账户充值: 上下限取字典配置 (1000~50000 分 = 10~500 元), 边界放行")
    void blockChainRechargeShouldUseConfiguredRange() {
        orderConfigRef.set(orderConfig(1_000L, 50_000L));
        when(cashPayService.orderPay(any())).thenReturn(new HuiFuPayRes());

        payOrderController.blockChainRecharge(new BigDecimal("10"), PaymentEnum.PayType.WX);
        payOrderController.blockChainRecharge(new BigDecimal("500"), PaymentEnum.PayType.WX);
        assertThrows(BusinessException.class,
                () -> payOrderController.blockChainRecharge(new BigDecimal("9.99"), PaymentEnum.PayType.WX));
        assertThrows(BusinessException.class,
                () -> payOrderController.blockChainRecharge(new BigDecimal("500.01"), PaymentEnum.PayType.WX));

        verify(cashPayService, times(2)).orderPay(any());
    }

    private OrderPayReq captureOrderPayReq() {
        ArgumentCaptor<OrderPayReq> captor = ArgumentCaptor.forClass(OrderPayReq.class);
        verify(cashPayService).orderPay(captor.capture());
        return captor.getValue();
    }

    private ChannelConfigVO channelConfig(Integer minimumWithdrawalAmount) {
        ChannelConfigVO config = new ChannelConfigVO();
        // 入参为分, Money.of(Integer)=分
        config.setMinimumWithdrawalAmount(Money.of(minimumWithdrawalAmount));
        return config;
    }

    private OrderConfigVO orderConfig(long minCent, long maxCent) {
        OrderConfigVO config = new OrderConfigVO();
        // 字典单位分: 100 分 = 1 元
        config.setRechargeMinAmount(Money.of(minCent));
        config.setRechargeMaxAmount(Money.of(maxCent));
        return config;
    }
}
