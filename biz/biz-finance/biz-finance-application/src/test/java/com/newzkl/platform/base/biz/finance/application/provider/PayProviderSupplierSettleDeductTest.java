package com.newzkl.platform.base.biz.finance.application.provider;

import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SupplierSettleReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code PayProvider#supplierSettle} 反向结算/欠款口径测试 (A7/A8 签字)
 *
 * <p>负结算额从 {@code SUPPLIER_INCOME} 扣回, 科目允许负数形成欠款; 不抽保证金、不阻断。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("供应商结算打款/反向扣款")
class PayProviderSupplierSettleDeductTest {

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
    @DisplayName("负结算额: 从收益账户扣回, 记反向结算扣款流水")
    void negativeSettleShouldDeductIncome() {
        PayProvider provider = provider();

        provider.supplierSettle(req(Money.of(-3_000L)));

        AccountPurseAlterRecordReq record = captureSub();
        assertEquals(3_000L, record.getAmount().getCent());
        assertEquals(PurseEnum.User.SUPPLIER, record.getAccountType());
        assertEquals(PurseEnum.Type.SUPPLIER_INCOME, record.getPurseType());
        assertEquals(PurseEnum.AlterType.SUPPLIER_SETTLE_DEDUCT, record.getAlterType());
        verify(purseDomain, never()).addAmount(org.mockito.ArgumentMatchers.any(AccountPurseAlterRecordReq.class));
    }

    @Test
    @DisplayName("正结算额: 进收益账户, 记正向结算流水")
    void positiveSettleShouldAddIncome() {
        ConfigSupplierVO config = new ConfigSupplierVO();
        config.setDepositSettleSub(0);
        when(purseConfigDomain.querySupplierConfig()).thenReturn(config);
        PayProvider provider = provider();

        provider.supplierSettle(req(Money.of(10_000L)));

        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(purseDomain).addAmount(captor.capture());
        AccountPurseAlterRecordReq record = captor.getValue();
        assertEquals(10_000L, record.getAmount().getCent());
        assertEquals(PurseEnum.Type.SUPPLIER_INCOME, record.getPurseType());
        assertEquals(PurseEnum.AlterType.SUPPLIER_SETTLE, record.getAlterType());
        verify(purseDomain, never()).subAmount(org.mockito.ArgumentMatchers.any(AccountPurseAlterRecordReq.class));
    }

    @Test
    @DisplayName("保证金抽成 10%: 42500 拆 4250 进 PROMISE / 38250 进收益, 返回 4250 供结算单回写")
    void positiveSettleWithDepositShouldSplitAndReturnDeposit() {
        ConfigSupplierVO config = new ConfigSupplierVO();
        config.setDepositSettleSub(10);
        when(purseConfigDomain.querySupplierConfig()).thenReturn(config);
        // recordReq 在两次入账间被复用, 按调用时刻快照科目与金额
        java.util.List<String> snapshots = new java.util.ArrayList<>();
        org.mockito.Mockito.doAnswer(inv -> {
            AccountPurseAlterRecordReq r = inv.getArgument(0);
            snapshots.add(r.getPurseType() + ":" + r.getAmount().getCent());
            return null;
        }).when(purseDomain).addAmount(org.mockito.ArgumentMatchers.any(AccountPurseAlterRecordReq.class));
        PayProvider provider = provider();

        Money deposit = provider.supplierSettle(req(Money.of(4_250_000L)));

        assertEquals(425_000L, deposit.getCent());
        assertEquals(java.util.List.of(PurseEnum.Type.PROMISE + ":425000",
                PurseEnum.Type.SUPPLIER_INCOME + ":3825000"), snapshots);
    }

    @Test
    @DisplayName("零结算额: 不动账")
    void zeroSettleShouldNotTouchPurse() {
        PayProvider provider = provider();

        assertEquals(0L, provider.supplierSettle(req(Money.ZERO)).getCent());

        verify(purseDomain, never()).addAmount(org.mockito.ArgumentMatchers.any(AccountPurseAlterRecordReq.class));
        verify(purseDomain, never()).subAmount(org.mockito.ArgumentMatchers.any(AccountPurseAlterRecordReq.class));
    }

    private PayProvider provider() {
        return new PayProvider(paymentDomain, purseDomain, purseConfigDomain, cashPayService, messageApi, accountApi);
    }

    private AccountPurseAlterRecordReq captureSub() {
        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(purseDomain).subAmount(captor.capture());
        return captor.getValue();
    }

    private SupplierSettleReq req(Money settleAmount) {
        SupplierSettleReq req = new SupplierSettleReq();
        req.setAccountId(44L);
        req.setSettleAmount(settleAmount);
        req.setJoinSettleOrderNo("SETTLE-REVERSE-1");
        return req;
    }
}
