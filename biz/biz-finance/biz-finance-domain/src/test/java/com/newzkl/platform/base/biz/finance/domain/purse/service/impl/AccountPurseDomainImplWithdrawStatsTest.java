package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.CciCommissionApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 账户查询待入账/提现中/已提现金额回填测试
 *
 * <p>余额提现场景出参: 余额科目回填待入账 (分佣记录 WAIT_ENTRY 按人汇总, 经 {@link CciCommissionApi}
 * 跨域读) 与提现中/已提现 (转出申请 AUDITING/SUCCESS 的 apply_amount 合计, 不扣手续费);
 * CCI 科目同口径回填三金额 (CCI 提现走余额同流程); 其余科目与缺账户上下文的行不外露三金额。</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账户查询待入账/提现金额")
class AccountPurseDomainImplWithdrawStatsTest {

    private static final Long ACCOUNT_ID = 100L;

    @Mock
    private AccountPurseRepository accountPurseRepository;

    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @Mock
    private CciCommissionApi cciCommissionApi;

    @Mock
    private WithdrawRepository withdrawRepository;

    @InjectMocks
    private AccountPurseDomainImpl accountPurseDomain;

    @Test
    @DisplayName("余额账户: 回填待入账 + 提现中 (AUDITING) + 已提现 (SUCCESS)")
    void queryAccountPurse_shouldFillAllStatsForBalance() {
        AccountPurseVO balance = new AccountPurseVO();
        balance.setPurseType(PurseEnum.Type.BALANCE);
        balance.setAccountId(ACCOUNT_ID);
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(balance));
        when(cciCommissionApi.sumPendingCommission(PurseEnum.Type.BALANCE, ACCOUNT_ID)).thenReturn(Money.of("558.88"));
        when(withdrawRepository.sumRollOutApplyAmount(ACCOUNT_ID, PurseEnum.User.MEMBER, PurseEnum.Type.BALANCE,
                List.of(AuditEnum.State.AUDITING))).thenReturn(Money.of("558.88"));
        when(withdrawRepository.sumRollOutApplyAmount(ACCOUNT_ID, PurseEnum.User.MEMBER, PurseEnum.Type.BALANCE,
                List.of(AuditEnum.State.SUCCESS))).thenReturn(Money.of("552228.88"));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.MEMBER);
        List<AccountPurseVO> result = accountPurseDomain.queryAccountPurse(query);

        assertEquals(1, result.size());
        assertEquals(0, Money.of("558.88").getAmount().compareTo(result.get(0).getPendingEntryAmount().getAmount()));
        assertEquals(0, Money.of("558.88").getAmount().compareTo(result.get(0).getWithdrawAuditingAmount().getAmount()));
        assertEquals(0, Money.of("552228.88").getAmount().compareTo(result.get(0).getWithdrawPassedAmount().getAmount()));
        verify(withdrawRepository).sumRollOutApplyAmount(eq(ACCOUNT_ID), eq(PurseEnum.User.MEMBER),
                eq(PurseEnum.Type.BALANCE), eq(List.of(AuditEnum.State.AUDITING)));
        verify(withdrawRepository).sumRollOutApplyAmount(eq(ACCOUNT_ID), eq(PurseEnum.User.MEMBER),
                eq(PurseEnum.Type.BALANCE), eq(List.of(AuditEnum.State.SUCCESS)));
    }

    @Test
    @DisplayName("CCI 账户: 回填待入账 + 提现中 (AUDITING) + 已提现 (SUCCESS)")
    void queryAccountPurse_shouldFillAllStatsForCci() {
        AccountPurseVO cci = new AccountPurseVO();
        cci.setPurseType(PurseEnum.Type.CCI);
        cci.setAccountId(ACCOUNT_ID);
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(cci));
        when(cciCommissionApi.sumPendingCommission(PurseEnum.Type.CCI, ACCOUNT_ID)).thenReturn(Money.of("60"));
        when(withdrawRepository.sumRollOutApplyAmount(ACCOUNT_ID, PurseEnum.User.MEMBER, PurseEnum.Type.CCI,
                List.of(AuditEnum.State.AUDITING))).thenReturn(Money.of("20"));
        when(withdrawRepository.sumRollOutApplyAmount(ACCOUNT_ID, PurseEnum.User.MEMBER, PurseEnum.Type.CCI,
                List.of(AuditEnum.State.SUCCESS))).thenReturn(Money.of("30"));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.MEMBER);
        List<AccountPurseVO> result = accountPurseDomain.queryAccountPurse(query);

        assertEquals(1, result.size());
        assertEquals(0, Money.of("60").getAmount().compareTo(result.get(0).getPendingEntryAmount().getAmount()));
        assertEquals(0, Money.of("20").getAmount().compareTo(result.get(0).getWithdrawAuditingAmount().getAmount()));
        assertEquals(0, Money.of("30").getAmount().compareTo(result.get(0).getWithdrawPassedAmount().getAmount()));
        verify(withdrawRepository).sumRollOutApplyAmount(eq(ACCOUNT_ID), eq(PurseEnum.User.MEMBER),
                eq(PurseEnum.Type.CCI), eq(List.of(AuditEnum.State.AUDITING)));
        verify(withdrawRepository).sumRollOutApplyAmount(eq(ACCOUNT_ID), eq(PurseEnum.User.MEMBER),
                eq(PurseEnum.Type.CCI), eq(List.of(AuditEnum.State.SUCCESS)));
    }

    @Test
    @DisplayName("其他科目/缺账户上下文: 三金额不外露")
    void queryAccountPurse_shouldNotFillStatsForOtherPurseOrMissingAccount() {
        AccountPurseVO goodsSeat = new AccountPurseVO();
        goodsSeat.setPurseType(PurseEnum.Type.GOODS_SEAT);
        goodsSeat.setAccountId(ACCOUNT_ID);
        AccountPurseVO noAccount = new AccountPurseVO();
        noAccount.setPurseType(PurseEnum.Type.BALANCE);
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(goodsSeat, noAccount));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.SUPPLIER);
        List<AccountPurseVO> result = accountPurseDomain.queryAccountPurse(query);

        assertEquals(2, result.size());
        assertNull(result.get(0).getPendingEntryAmount());
        assertNull(result.get(0).getWithdrawAuditingAmount());
        assertNull(result.get(0).getWithdrawPassedAmount());
        assertNull(result.get(1).getPendingEntryAmount());
        assertNull(result.get(1).getWithdrawAuditingAmount());
        assertNull(result.get(1).getWithdrawPassedAmount());
        verifyNoInteractions(cciCommissionApi);
        verifyNoInteractions(withdrawRepository);
    }
}
