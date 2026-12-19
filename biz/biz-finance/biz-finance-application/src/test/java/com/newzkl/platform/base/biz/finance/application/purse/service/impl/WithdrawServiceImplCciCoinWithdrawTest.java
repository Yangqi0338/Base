package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciWithdrawRes;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuRollOutRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyAuditReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CCI币提现复用通用提现审核")
class WithdrawServiceImplCciCoinWithdrawTest {

    private static final Long ACCOUNT_ID = 1001L;
    private static final String CODE = "RO202612180001";

    @Mock
    private WithdrawDomain withdrawDomain;
    @Mock
    private AccountPurseDomain accountPurseService;
    @Mock
    private AccountPurseConfigRepository accountPurseConfigRepository;
    @Mock
    private AccountApi accountApi;
    @Mock
    private DictApi dictApi;
    @Mock
    private CciIncomeDomain cciIncomeDomain;

    private WithdrawServiceImpl withdrawService;

    @BeforeEach
    void setUp() {
        withdrawService = new WithdrawServiceImpl(withdrawDomain, accountPurseService,
                accountPurseConfigRepository, accountApi, dictApi, cciIncomeDomain);
    }

    @Test
    @DisplayName("申请: 校验开关与余额, 只扣减CCI币并落审核申请, 不换算不改资金池不入余额")
    void applyShouldDeductCciCoinAndCreateAuditApplication() {
        RollOutApplyReq req = buildApplyReq(Money.of("1000"));
        when(dictApi.cciCoinWithdrawEnabled()).thenReturn(true);
        when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(buildPurse(Money.of("2000"))));
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            withdrawService.rollOutApply(req);
        }

        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseService).subAmount(captor.capture());
        AccountPurseAlterRecordReq record = captor.getValue()[0];
        assertEquals(ACCOUNT_ID, record.getAccountId());
        assertEquals(PurseEnum.User.MEMBER, record.getAccountType());
        assertEquals(PurseEnum.Type.CCI_COIN, record.getPurseType());
        assertEquals(PurseEnum.AlterType.ROLL_OUT, record.getAlterType());
        assertEquals(Money.of("1000").getCent(), record.getAmount().getCent());
        verify(withdrawDomain).rollOutApply(req);
        verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq[].class));
        verifyNoInteractions(cciIncomeDomain);
        assertNull(req.getHandlingFee());
    }

    @Test
    @DisplayName("申请: 开关关闭拒绝, 不扣款不落申请")
    void applyShouldRejectWhenSwitchClosed() {
        RollOutApplyReq req = buildApplyReq(Money.of("1000"));
        when(dictApi.cciCoinWithdrawEnabled()).thenReturn(false);

        assertThrows(BusinessException.class, () -> withdrawService.rollOutApply(req));

        verifyNoInteractions(accountPurseService, withdrawDomain, cciIncomeDomain);
    }

    @Test
    @DisplayName("申请: CCI币余额不足拒绝, 不扣款不落申请")
    void applyShouldRejectWhenBalanceInsufficient() {
        RollOutApplyReq req = buildApplyReq(Money.of("1000"));
        when(dictApi.cciCoinWithdrawEnabled()).thenReturn(true);
        when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(buildPurse(Money.of("500"))));
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);

            assertThrows(BusinessException.class, () -> withdrawService.rollOutApply(req));
        }

        verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq[].class));
        verify(withdrawDomain, never()).rollOutApply(any());
        verifyNoInteractions(cciIncomeDomain);
    }

    @Test
    @DisplayName("申请: 数量非正拒绝, 不扣款不落申请")
    void applyShouldRejectNonPositiveQuantity() {
        RollOutApplyReq req = buildApplyReq(Money.ZERO);
        when(dictApi.cciCoinWithdrawEnabled()).thenReturn(true);

        assertThrows(BusinessException.class, () -> withdrawService.rollOutApply(req));

        verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq[].class));
        verify(withdrawDomain, never()).rollOutApply(any());
    }

    @Test
    @DisplayName("审核拒绝: 退回CCI币, 不换算不改资金池不入余额")
    void auditRejectShouldRefundCciCoinOnly() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.FAIL);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(true);
        when(withdrawDomain.rollOutApplyDetail(1L)).thenReturn(buildApplyVO());

        withdrawService.rollOutApplyAudit(req);

        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseService).refundAddAmount(captor.capture());
        AccountPurseAlterRecordReq record = captor.getValue()[0];
        assertEquals(ACCOUNT_ID, record.getAccountId());
        assertEquals(PurseEnum.Type.CCI_COIN, record.getPurseType());
        assertEquals(PurseEnum.AlterType.ROLL_OUT_REFUSE, record.getAlterType());
        assertEquals(Money.of("1000").getCent(), record.getAmount().getCent());
        assertEquals(CODE, record.getJoinRecordKey());
        verify(accountPurseService, never()).addAmount(any(AccountPurseAlterRecordReq[].class));
        verify(withdrawDomain, never()).alterRollOutHandlingFee(any(), any());
        verifyNoInteractions(cciIncomeDomain);
    }

    @Test
    @DisplayName("审核通过: 审核时按资金池换算, 到账入余额, 不走汇付")
    void auditApproveShouldConvertAndCreditBalance() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.SUCCESS);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(true);
        when(withdrawDomain.rollOutApplyDetail(1L)).thenReturn(buildApplyVO());
        when(cciIncomeDomain.withdraw(any(CciWithdrawReq.class))).thenReturn(buildWithdrawRes());
        when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(buildPurse(Money.of("100"))));

        try (MockedStatic<HuiFuMethod> huiFu = Mockito.mockStatic(HuiFuMethod.class)) {
            withdrawService.rollOutApplyAudit(req);
            huiFu.verify(() -> HuiFuMethod.rollOut(any()), never());
        }

        ArgumentCaptor<CciWithdrawReq> withdrawCaptor = ArgumentCaptor.forClass(CciWithdrawReq.class);
        verify(cciIncomeDomain).withdraw(withdrawCaptor.capture());
        assertEquals(CODE, withdrawCaptor.getValue().getBizNo());
        assertEquals(0, new BigDecimal("1000").compareTo(withdrawCaptor.getValue().getQuantity()));

        ArgumentCaptor<AccountPurseAlterRecordReq[]> captor =
                ArgumentCaptor.forClass(AccountPurseAlterRecordReq[].class);
        verify(accountPurseService).addAmount(captor.capture());
        AccountPurseAlterRecordReq record = captor.getValue()[0];
        assertEquals(ACCOUNT_ID, record.getAccountId());
        assertEquals(PurseEnum.User.MEMBER, record.getAccountType());
        assertEquals(PurseEnum.Type.BALANCE, record.getPurseType());
        assertEquals(PurseEnum.AlterType.CCI_COIN_WITHDRAW, record.getAlterType());
        assertEquals(Money.of("99").getCent(), record.getAmount().getCent());
        assertEquals(CODE, record.getJoinRecordKey());
        verify(withdrawDomain).alterRollOutHandlingFee(1L, Money.of("1"));
        verify(withdrawDomain).alterRollOutTripartiteState(1L, CommonEnum.YesOrNo.YES.getCode(), null);
        verify(accountPurseService, never()).subAmount(any(AccountPurseAlterRecordReq[].class));
        verify(accountPurseService, never()).addAccountPurse(any());
    }

    @Test
    @DisplayName("审核通过: 余额科目缺失时先补建再入账")
    void auditApproveShouldCreateMissingBalancePurse() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.SUCCESS);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(true);
        when(withdrawDomain.rollOutApplyDetail(1L)).thenReturn(buildApplyVO());
        when(cciIncomeDomain.withdraw(any(CciWithdrawReq.class))).thenReturn(buildWithdrawRes());
        when(accountPurseService.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(List.of());

        withdrawService.rollOutApplyAudit(req);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AddAccountPurseReq>> addPurseCaptor = ArgumentCaptor.forClass(List.class);
        verify(accountPurseService).addAccountPurse(addPurseCaptor.capture());
        AddAccountPurseReq addReq = addPurseCaptor.getValue().getFirst();
        assertEquals(ACCOUNT_ID, addReq.getAccountId());
        assertEquals(PurseEnum.User.MEMBER, addReq.getAccountType());
        assertEquals(PurseEnum.Type.BALANCE, addReq.getPurseType());
        verify(accountPurseService).addAmount(any(AccountPurseAlterRecordReq[].class));
    }

    @Test
    @DisplayName("重复审核: 状态更新未命中时跳过换算与入账")
    void duplicateAuditShouldSkipWhenStateUpdateMisses() {
        RollOutApplyAuditReq req = buildAuditReq(AuditEnum.State.SUCCESS);
        when(withdrawDomain.rollOutApplyAudit(req)).thenReturn(false);

        HuiFuRollOutRes res = withdrawService.rollOutApplyAudit(req);

        assertEquals(new HuiFuRollOutRes(), res);
        verify(withdrawDomain, never()).rollOutApplyDetail(any());
        verifyNoInteractions(cciIncomeDomain, accountPurseService);
    }

    private RollOutApplyReq buildApplyReq(Money amount) {
        RollOutApplyReq req = new RollOutApplyReq();
        req.setAccountType(PurseEnum.User.MEMBER);
        req.setPurseType(PurseEnum.Type.CCI_COIN);
        req.setAmount(amount);
        return req;
    }

    private RollOutApplyAuditReq buildAuditReq(AuditEnum.State state) {
        RollOutApplyAuditReq req = new RollOutApplyAuditReq();
        req.setRollOutApplyId(1L);
        req.setAuditSate(state);
        return req;
    }

    private RollOutApplyVO buildApplyVO() {
        RollOutApplyVO vo = new RollOutApplyVO();
        vo.setId(1L);
        vo.setCode(CODE);
        vo.setCreatorId(ACCOUNT_ID);
        vo.setAccountType(PurseEnum.User.MEMBER);
        vo.setPurseType(PurseEnum.Type.CCI_COIN);
        vo.setApplyAmount(Money.of("1000"));
        return vo;
    }

    private AccountPurseVO buildPurse(Money amount) {
        AccountPurseVO vo = new AccountPurseVO();
        vo.setAccountId(ACCOUNT_ID);
        vo.setAccountType(PurseEnum.User.MEMBER);
        vo.setPurseType(PurseEnum.Type.CCI_COIN);
        vo.setAmount(amount);
        return vo;
    }

    private CciWithdrawRes buildWithdrawRes() {
        CciWithdrawRes res = new CciWithdrawRes();
        res.setQuantity(new BigDecimal("1000"));
        res.setUnitPrice(new BigDecimal("0.10000000"));
        res.setGrossAmount(Money.of("100"));
        res.setFeeAmount(Money.of("1"));
        res.setCreditedAmount(Money.of("99"));
        res.setNewUnitPrice(new BigDecimal("0.10000000"));
        return res;
    }
}
