package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.spi.AppMarketRewardPlanSpi;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 单账户查询待入账/提现中/已提现/已使用金额回填测试
 *
 * <p>锁定二期口径: 余额与CCI币待入账取 appmarket_reward_plan 待发放金额;
 * 余额仍回填提现中/已提现; CCI币不回填提现中/已提现; 一期 CCI 不再回填</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("单账户查询二期金额回填")
class AccountPurseDomainImplWithdrawStatsTest {

    private static final Long ACCOUNT_ID = 100L;

    @Mock
    private AccountPurseRepository accountPurseRepository;
    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;
    @Mock
    private AccountApi accountApi;
    @Mock
    private WithdrawRepository withdrawRepository;
    @Mock
    private ObjectProvider<AppMarketRewardPlanSpi> rewardPlanSpiProvider;
    @Mock
    private AppMarketRewardPlanSpi rewardPlanSpi;

    @Test
    @DisplayName("余额账户: 待入账取奖励计划 SPI + 提现中 (AUDITING) + 已提现 (SUCCESS)")
    void queryAccountPurse_shouldFillAllStatsForBalance() throws Exception {
        AccountPurseVO balance = new AccountPurseVO();
        balance.setPurseType(PurseEnum.Type.BALANCE);
        balance.setAccountId(ACCOUNT_ID);
        balance.setAccountType(PurseEnum.User.MEMBER);
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(balance));
        when(rewardPlanSpi.sumPendingInstallmentByAccounts(PurseEnum.Type.BALANCE, List.of(ACCOUNT_ID)))
                .thenReturn(Map.of(ACCOUNT_ID, Money.of("558.88")));
        when(rewardPlanSpiProvider.getIfAvailable()).thenReturn(rewardPlanSpi);
        when(withdrawRepository.sumRollOutApplyAmount(ACCOUNT_ID, PurseEnum.User.MEMBER, PurseEnum.Type.BALANCE,
                List.of(AuditEnum.State.AUDITING))).thenReturn(Money.of("558.88"));
        when(withdrawRepository.sumRollOutApplyAmount(ACCOUNT_ID, PurseEnum.User.MEMBER, PurseEnum.Type.BALANCE,
                List.of(AuditEnum.State.SUCCESS))).thenReturn(Money.of("552228.88"));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.MEMBER);
        List<AccountPurseVO> result = accountPurseDomain().queryAccountPurse(query);

        assertEquals(1, result.size());
        assertEquals(Money.of("558.88").getCent(), result.get(0).getPendingEntryAmount().getCent());
        assertEquals(Money.of("558.88").getCent(), result.get(0).getWithdrawAuditingAmount().getCent());
        assertEquals(Money.of("552228.88").getCent(), result.get(0).getWithdrawPassedAmount().getCent());
        assertNull(result.get(0).getUsedAmount());
        verify(rewardPlanSpi, never()).sumPendingInstallment(any());
    }

    @Test
    @DisplayName("CCI币账户: 待入账取 SPI, 不回填提现中/已提现, 已使用=累计-余额")
    void queryAccountPurse_shouldFillPendingAndUsedForCciCoin() throws Exception {
        AccountPurseVO cciCoin = new AccountPurseVO();
        cciCoin.setPurseType(PurseEnum.Type.CCI_COIN);
        cciCoin.setAccountId(ACCOUNT_ID);
        cciCoin.setAccountType(PurseEnum.User.MEMBER);
        cciCoin.setAmount(Money.of("10"));
        cciCoin.setTotalAmount(Money.of("30"));
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(cciCoin));
        when(rewardPlanSpi.sumPendingInstallmentByAccounts(PurseEnum.Type.CCI_COIN, List.of(ACCOUNT_ID)))
                .thenReturn(Map.of(ACCOUNT_ID, Money.of("60")));
        when(rewardPlanSpiProvider.getIfAvailable()).thenReturn(rewardPlanSpi);

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.MEMBER);
        List<AccountPurseVO> result = accountPurseDomain().queryAccountPurse(query);

        assertEquals(1, result.size());
        assertEquals(Money.of("60").getCent(), result.get(0).getPendingEntryAmount().getCent());
        assertEquals(Money.of("20").getCent(), result.get(0).getUsedAmount().getCent());
        assertNull(result.get(0).getWithdrawAuditingAmount());
        assertNull(result.get(0).getWithdrawPassedAmount());
        verify(withdrawRepository, never()).sumRollOutApplyAmount(any(), any(), any(), any());
    }

    @Test
    @DisplayName("SPI 缺失: 余额/CCI币待入账按0返回, 提现统计仍正常")
    void queryAccountPurse_shouldDegradePendingWhenSpiMissing() throws Exception {
        AccountPurseVO balance = new AccountPurseVO();
        balance.setPurseType(PurseEnum.Type.BALANCE);
        balance.setAccountId(ACCOUNT_ID);
        balance.setAccountType(PurseEnum.User.MEMBER);
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(balance));
        when(rewardPlanSpiProvider.getIfAvailable()).thenReturn(null);
        when(withdrawRepository.sumRollOutApplyAmount(ACCOUNT_ID, PurseEnum.User.MEMBER, PurseEnum.Type.BALANCE,
                List.of(AuditEnum.State.AUDITING))).thenReturn(Money.of("10"));
        when(withdrawRepository.sumRollOutApplyAmount(ACCOUNT_ID, PurseEnum.User.MEMBER, PurseEnum.Type.BALANCE,
                List.of(AuditEnum.State.SUCCESS))).thenReturn(Money.of("20"));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.MEMBER);
        List<AccountPurseVO> result = accountPurseDomain().queryAccountPurse(query);

        assertEquals(Money.ZERO, result.get(0).getPendingEntryAmount());
        assertEquals(Money.of("10").getCent(), result.get(0).getWithdrawAuditingAmount().getCent());
        assertEquals(Money.of("20").getCent(), result.get(0).getWithdrawPassedAmount().getCent());
    }

    @Test
    @DisplayName("一期 CCI 与其他科目: 不外露待入账/提现/已使用")
    void queryAccountPurse_shouldNotFillStatsForLegacyCciOrOtherPurse() throws Exception {
        AccountPurseVO cci = new AccountPurseVO();
        cci.setPurseType(PurseEnum.Type.CCI);
        cci.setAccountId(ACCOUNT_ID);
        AccountPurseVO goodsSeat = new AccountPurseVO();
        goodsSeat.setPurseType(PurseEnum.Type.GOODS_SEAT);
        goodsSeat.setAccountId(ACCOUNT_ID);
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(cci, goodsSeat));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.MEMBER);
        List<AccountPurseVO> result = accountPurseDomain().queryAccountPurse(query);

        assertEquals(2, result.size());
        for (AccountPurseVO row : result) {
            assertNull(row.getPendingEntryAmount());
            assertNull(row.getWithdrawAuditingAmount());
            assertNull(row.getWithdrawPassedAmount());
            assertNull(row.getUsedAmount());
        }
        verifyNoInteractions(withdrawRepository, rewardPlanSpi);
    }

    @Test
    @DisplayName("缺账户上下文: 不外露三金额")
    void queryAccountPurse_shouldNotFillStatsWhenAccountIdMissing() throws Exception {
        AccountPurseVO noAccount = new AccountPurseVO();
        noAccount.setPurseType(PurseEnum.Type.BALANCE);
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class)))
                .thenReturn(List.of(noAccount));

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountType(PurseEnum.User.MEMBER);
        List<AccountPurseVO> result = accountPurseDomain().queryAccountPurse(query);

        assertNull(result.get(0).getPendingEntryAmount());
        assertNull(result.get(0).getWithdrawAuditingAmount());
        assertNull(result.get(0).getWithdrawPassedAmount());
        verifyNoInteractions(withdrawRepository, rewardPlanSpi);
    }

    private AccountPurseDomainImpl accountPurseDomain() throws Exception {
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository,
                accountPurseAlterRecordAssembler, accountApi, withdrawRepository);
        Field field = AccountPurseDomainImpl.class.getDeclaredField("appMarketRewardPlanSpiProvider");
        field.setAccessible(true);
        field.set(domain, rewardPlanSpiProvider);
        return domain;
    }
}
