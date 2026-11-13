package com.newzkl.platform.base.biz.finance.application.pay.service.impl;

import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.CourseApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.NotifyApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.OrderApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.PackOrderApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.application.purse.service.ComputingRechargeService;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code CashPayServiceImpl.alterPayState} 算力充值回调入账测试
 *
 * <p>锁定口径: 三方支付成功回调按 COMPUTING_RECHARGE 路由, 读当前比例换算 (分 × ratio,
 * 不做下单比例快照) 后入 COMPUTING 科目并落变动流水; 支付单已非待支付 (重复回调) 不重复入账。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("算力充值三方回调入账")
class CashPayServiceImplComputingRechargeCallbackTest {

    private static final String TRADE_NO = "T20261111001";
    private static final Long SUPPLIER_ID = 90001L;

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
    private ComputingRechargeService computingRechargeService;
    @Mock
    private NotifyApi notifyApi;
    @Mock
    private CourseApi courseApi;
    @Mock
    private AccountApi accountApi;
    @Mock
    private StoreApi storeApi;
    @Mock
    private PackOrderApi packOrderApi;
    @Mock
    private OrderApi orderApi;

    private CashPayServiceImpl cashPayService;

    /**
     * 测试环境 decorateAmount 走 dev 分支返回 0.01, mock 固定为元字符串以通过金额一致性校验
     */
    private MockedStatic<HuiFuMethod> huiFuMethod;

    /**
     * 回调末尾写支付状态缓存依赖 Redisson, 测试环境无客户端, mock 掉
     */
    private MockedStatic<RedisUtil> redisUtil;

//    @BeforeEach
//    void setUp() {
//        cashPayService = new CashPayServiceImpl(orderPayService, accountPurseService, accountPurseConfigDomain,
//                dictApi, goodsSeatService, computingRechargeService, notifyApi, courseApi, accountApi, storeApi, packOrderApi, orderApi);
//        huiFuMethod = mockStatic(HuiFuMethod.class);
//        huiFuMethod.when(() -> HuiFuMethod.decorateAmount(Money.of(1000L))).thenReturn("10.00");
//        redisUtil = mockStatic(RedisUtil.class);
//    }

    @AfterEach
    void tearDown() {
        huiFuMethod.close();
        redisUtil.close();
    }

    @Test
    @DisplayName("支付成功回调: 按当前比例换算入 COMPUTING 科目")
    void callbackShouldConvertAndAddComputing() {
        when(orderPayService.alterPayState(TRADE_NO, "HF1")).thenReturn(true);
        when(orderPayService.tradeOrderQuery(TRADE_NO)).thenReturn(tradeOrder());
        when(accountPurseConfigDomain.convertToComputing(Money.of(1000L))).thenReturn(7000L);

        cashPayService.alterPayState(TRADE_NO, "HF1", "10.00");

        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(accountPurseService).addAmount(captor.capture());
        AccountPurseAlterRecordReq record = captor.getValue();
        assertEquals(PurseEnum.Type.COMPUTING, record.getPurseType());
        assertEquals(PurseEnum.User.SUPPLIER, record.getAccountType());
        assertEquals(Money.of(7000L), record.getAmount());
        assertEquals(PurseEnum.AlterType.COMPUTING_RECHARGE, record.getAlterType());
        assertEquals(TRADE_NO, record.getJoinRecordKey());
        assertEquals(SUPPLIER_ID, record.getAccountId());
        assertEquals("关联单号:{T20261111001},充值金额:{¥10.00},备注:{微信支付}", record.getRemark());
    }

    @Test
    @DisplayName("重复回调: 支付单已非待支付, 不重复入账")
    void duplicateCallbackShouldNotAddAgain() {
        when(orderPayService.alterPayState(TRADE_NO, "HF1")).thenReturn(false);

        cashPayService.alterPayState(TRADE_NO, "HF1", "10.00");

        verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq[].class));
    }

    /**
     * 构造算力充值支付单回查结果 (10 元, 供应商身份)
     *
     * @return 支付单信息
     */
    private static TradeOrderInfoRes tradeOrder() {
        TradeOrderInfoRes tradeOrder = new TradeOrderInfoRes();
        tradeOrder.setTradeNo(TRADE_NO);
        tradeOrder.setAccountId(SUPPLIER_ID);
        tradeOrder.setIdentity(AccountEnum.Identity.SUPPLIER);
        tradeOrder.setPayAmount(Money.of(1000L));
        tradeOrder.setPayType(PaymentEnum.PayType.WX);
        tradeOrder.setConsumeType(EarningsEnum.ConsumeType.COMPUTING_RECHARGE);
        return tradeOrder;
    }
}
