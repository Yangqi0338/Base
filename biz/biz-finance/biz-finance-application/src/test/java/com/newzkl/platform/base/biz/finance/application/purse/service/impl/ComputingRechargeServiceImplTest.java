package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code ComputingRechargeServiceImpl} 算力充值写链路测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器、不连 DB。锁定口径:
 * ① 营销金余额充值单事务即时结算: 落支付单 → 扣营销金(元) → 换算加算力(整值) → 支付单置成功,
 * 两条流水共用同一 tradeNo, 支付单与流水只存元金额;
 * ② 营销金不足/比例未配置时异常传播并阻断后续动账;
 * ③ 三方支付只落单拉起支付, 动账留给回调;
 * ④ 充值金额沿用 ORDER_CONFIG 单笔上下限统一入口。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("算力充值应用服务")
class ComputingRechargeServiceImplTest {

    private static final Money TEN_YUAN = Money.of(1000L);

    @Mock
    private AccountPurseDomain accountPurseDomain;
    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private PaymentDomain paymentDomain;
    @Mock
    private DictApi dictApi;

    private ComputingRechargeServiceImpl computingRechargeService;

    @BeforeEach
    void setUp() {
        computingRechargeService = new ComputingRechargeServiceImpl(accountPurseDomain,
                accountPurseConfigDomain, paymentDomain, dictApi);
    }

    @Test
    @DisplayName("营销金充值: 单事务扣金加算力, 两流水共用 tradeNo, 支付单置成功")
    void rechargeByMarketingGold() {
        when(dictApi.queryOrderConfig()).thenReturn(new OrderConfigVO());
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T1");
        when(accountPurseConfigDomain.convertToComputing(TEN_YUAN)).thenReturn(7000L);
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        OrderPayReq result = computingRechargeService.supplierComputingRecharge(TEN_YUAN, PaymentEnum.PayType.MARKETING);

        assertNull(result);
        // 支付单存元金额, orderInfo 为金额字符串
        OrderPayReq payReq = captureSaveReq();
        assertEquals(EarningsEnum.ConsumeType.COMPUTING_RECHARGE, payReq.getConsumeType());
        assertEquals(TEN_YUAN, payReq.getOrderAmount());
        assertEquals(TEN_YUAN, payReq.getPayAmount());
        // 扣营销金 (元金额)
        AccountPurseAlterRecordReq goldSub = captureSubReq();
        assertEquals(PurseEnum.Type.MARKETING, goldSub.getPurseType());
        assertEquals(PurseEnum.User.SUPPLIER, goldSub.getAccountType());
        assertEquals(TEN_YUAN, goldSub.getAmount());
        assertEquals(PurseEnum.AlterType.COMPUTING_RECHARGE, goldSub.getAlterType());
        assertEquals("T1", goldSub.getJoinRecordKey());
        assertEquals("充值10元，到账7000算力", goldSub.getRemark());
        // 加算力 (整值), 同一 tradeNo
        AccountPurseAlterRecordReq computingAdd = captureAddReq();
        assertEquals(PurseEnum.Type.COMPUTING, computingAdd.getPurseType());
        assertEquals(Money.of(7000L), computingAdd.getAmount());
        assertEquals("T1", computingAdd.getJoinRecordKey());
        assertEquals("关联单号:{T1},充值金额:{¥10.00},备注:{运营账户支付}", computingAdd.getRemark());
        verify(paymentDomain).alterPayState("T1", null);
    }

    @Test
    @DisplayName("营销金不足: 异常传播, 不加算力不置成功")
    void rechargeByMarketingGoldShouldFailWhenBalanceInsufficient() {
        when(dictApi.queryOrderConfig()).thenReturn(new OrderConfigVO());
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T2");
        when(accountPurseConfigDomain.convertToComputing(TEN_YUAN)).thenReturn(7000L);
        doThrow(new BusinessException(500, "账户余额不足")).when(accountPurseDomain).subAmount(any(AccountPurseAlterRecordReq[].class));

        assertThrows(BusinessException.class,
                () -> computingRechargeService.supplierComputingRecharge(TEN_YUAN, PaymentEnum.PayType.MARKETING));

        verify(accountPurseDomain, never()).addAmount(any(AccountPurseAlterRecordReq[].class));
        verify(paymentDomain, never()).alterPayState(any(), isNull());
    }

    @Test
    @DisplayName("比例未配置: 异常传播, 不动账")
    void rechargeShouldFailWhenRatioMissing() {
        when(dictApi.queryOrderConfig()).thenReturn(new OrderConfigVO());
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T3");
        when(accountPurseConfigDomain.convertToComputing(TEN_YUAN)).thenThrow(new BusinessException(2402, "算力兑换比例未配置"));

        assertThrows(BusinessException.class,
                () -> computingRechargeService.supplierComputingRecharge(TEN_YUAN, PaymentEnum.PayType.MARKETING));

        verify(accountPurseDomain, never()).subAmount(any(AccountPurseAlterRecordReq[].class));
        verify(accountPurseDomain, never()).addAmount(any(AccountPurseAlterRecordReq[].class));
    }

    @Test
    @DisplayName("三方支付: 只落支付单拉起支付, 动账留给回调")
    void rechargeByThirdPartyPay() {
        when(dictApi.queryOrderConfig()).thenReturn(new OrderConfigVO());

        OrderPayReq result = computingRechargeService.supplierComputingRecharge(TEN_YUAN, PaymentEnum.PayType.WX);

        assertEquals(EarningsEnum.ConsumeType.COMPUTING_RECHARGE, result.getConsumeType());
        assertEquals(TEN_YUAN, result.getOrderAmount());
        assertEquals(TEN_YUAN, result.getPayAmount());
        assertEquals(PaymentEnum.PayType.WX, result.getPayType());
        assertEquals("10.00", result.getOrderInfo());
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
        verify(accountPurseDomain, never()).subAmount(any(AccountPurseAlterRecordReq[].class));
        verify(accountPurseDomain, never()).addAmount(any(AccountPurseAlterRecordReq[].class));
    }

    @Test
    @DisplayName("金额越界: 沿用 ORDER_CONFIG 上下限统一入口拒绝")
    void rechargeShouldRejectWhenAmountOutOfRange() {
        when(dictApi.queryOrderConfig()).thenReturn(new OrderConfigVO());

        // 字典缺键回退默认下限 1 元, 0.5 元被拒
        assertThrows(BusinessException.class,
                () -> computingRechargeService.supplierComputingRecharge(Money.of(50L), PaymentEnum.PayType.MARKETING));
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
    }

    private OrderPayReq captureSaveReq() {
        ArgumentCaptor<OrderPayReq> captor = ArgumentCaptor.forClass(OrderPayReq.class);
        verify(paymentDomain).saveOrderPayRecord(captor.capture(), isNull());
        return captor.getValue();
    }

    private AccountPurseAlterRecordReq captureSubReq() {
        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain).subAmount(captor.capture());
        return captor.getValue()[0];
    }

    private AccountPurseAlterRecordReq captureAddReq() {
        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseDomain).addAmount(captor.capture());
        return captor.getValue()[0];
    }
}
