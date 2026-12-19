package com.newzkl.platform.base.biz.finance.application.provider;

import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.MemberRefundRes;
import com.newzkl.platform.base.common.ddd.facade.SellAfterRefundReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code PayProvider#sellAfterRefund} 渠道商返还口径测试 (A3 签字: 返毛利, 服务费不退)
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("售后退款渠道商返还")
class PayProviderSellAfterRefundTest {

    @Mock
    private PaymentDomain paymentDomain;
    @Mock
    private AccountPurseDomain purseDomain;
    @Mock
    private AccountPurseConfigDomain purseConfigDomain;
    @Mock
    private CashPayService cashPayService;
    @Mock
    private MessageApi messageApi;
    @Mock
    private AccountApi accountApi;

    @Test
    @DisplayName("显式传入毛利: 采购金只加毛利, 不再加退款额+服务费")
    void marginAmountShouldReplaceLegacyFormula() {
        when(paymentDomain.tradeOrderQueryByOrderNo(anyString())).thenReturn(null);
        PayProvider provider = provider();

        MemberRefundRes res = provider.sellAfterRefund(req(Money.of(10_000L), Money.of(500L), Money.of(4_000L)));

        assertNull(res.getRefundWarnMsg());
        AccountPurseAlterRecordReq record = captureRecord();
        assertEquals(4_000L, record.getAmount().getCent());
        assertEquals(PurseEnum.User.CHANNEL, record.getAccountType());
        assertEquals(PurseEnum.Type.PURCHASE, record.getPurseType());
        assertEquals(PurseEnum.AlterType.SELL_AFTER, record.getAlterType());
    }

    @Test
    @DisplayName("存量调用方未传毛利: 回退旧口径 退款额+服务费")
    void nullMarginShouldFallbackToLegacyFormula() {
        when(paymentDomain.tradeOrderQueryByOrderNo(anyString())).thenReturn(null);
        PayProvider provider = provider();

        provider.sellAfterRefund(req(Money.of(10_000L), Money.of(500L), null));

        assertEquals(10_500L, captureRecord().getAmount().getCent());
    }

    @Test
    @DisplayName("毛利为零: 不动采购金账户")
    void zeroMarginShouldNotTouchPurse() {
        when(paymentDomain.tradeOrderQueryByOrderNo(anyString())).thenReturn(null);
        PayProvider provider = provider();

        provider.sellAfterRefund(req(Money.of(10_000L), Money.of(500L), Money.ZERO));

        verify(purseDomain, never()).refundAddAmount(org.mockito.ArgumentMatchers.any(AccountPurseAlterRecordReq.class));
    }

    private PayProvider provider() {
        return new PayProvider(paymentDomain, purseDomain, purseConfigDomain, cashPayService, messageApi, accountApi);
    }

    private AccountPurseAlterRecordReq captureRecord() {
        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(purseDomain).refundAddAmount(captor.capture());
        return captor.getValue();
    }

    private SellAfterRefundReq req(Money refundAmount, Money serviceAmount, Money marginAmount) {
        SellAfterRefundReq req = new SellAfterRefundReq();
        req.setAccountId(44L);
        req.setOrderNo("ORDER-1");
        req.setSellAfterOrderNo("REFUND-1");
        req.setRefundAmount(refundAmount);
        req.setServiceAmount(serviceAmount);
        req.setMarginAmount(marginAmount);
        return req;
    }
}
