package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.spi.AppMarketRewardPlanSpi;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.dto.PurseAggregateDTO;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseUserPageQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PurseUserVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("余额与 CCI币账户二期查询")
class AccountPurseDomainImplBalanceTest {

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
    @DisplayName("余额汇总: 待入账金额取奖励计划 SPI")
    void balanceSummaryUsesRewardPlanSpi() throws Exception {
        PurseAggregateDTO dto = new PurseAggregateDTO();
        dto.setAmount(Money.of(999L));
        dto.setTotalAmount(Money.of(1200L));
        when(accountPurseRepository.sumPurseAggregate(PurseEnum.Type.BALANCE)).thenReturn(dto);
        when(rewardPlanSpi.sumPendingInstallment(PurseEnum.Type.BALANCE)).thenReturn(Money.of(999900L));
        when(rewardPlanSpiProvider.getIfAvailable()).thenReturn(rewardPlanSpi);
        AccountPurseDomainImpl domain = domainWithProvider();

        PurseAggregateDTO result = domain.queryPurseAggregate(PurseEnum.Type.BALANCE);

        assertEquals(999L, result.getAmount().getCent());
        assertEquals(999900L, result.getPendingEntryAmount().getCent());
    }

    @Test
    @DisplayName("CCI币汇总: reward_kind 由 SPI 处理, 缺失时待入账为 0")
    void cciSummaryMissingSpiReturnsZero() throws Exception {
        PurseAggregateDTO dto = new PurseAggregateDTO();
        dto.setAmount(Money.of(10L));
        dto.setTotalAmount(Money.of(20L));
        when(accountPurseRepository.sumPurseAggregate(PurseEnum.Type.CCI_COIN)).thenReturn(dto);
        when(rewardPlanSpiProvider.getIfAvailable()).thenReturn(null);
        AccountPurseDomainImpl domain = domainWithProvider();

        PurseAggregateDTO result = domain.queryPurseAggregate(PurseEnum.Type.CCI_COIN);

        assertEquals(0L, result.getPendingEntryAmount().getCent());
    }

    @Test
    @DisplayName("汇总: 一期 CCI(14) 与 TOTAL 不支持")
    void summaryRejectsCciAndTotal() throws Exception {
        AccountPurseDomainImpl domain = domainWithProvider();

        assertThrows(BusinessException.class, () -> domain.queryPurseAggregate(PurseEnum.Type.CCI));
        assertThrows(BusinessException.class, () -> domain.queryPurseAggregate(PurseEnum.Type.TOTAL));
    }

    @Test
    @DisplayName("用户列表: 回填余额、已发放奖励与账号资料")
    void userPageFillsBalanceSettledAndAccountInfo() throws Exception {
        AccountPurseVO first = new AccountPurseVO();
        first.setAccountId(1L);
        first.setAmount(Money.of("100"));
        AccountPurseVO second = new AccountPurseVO();
        second.setAccountId(2L);
        second.setAmount(Money.of("200"));
        Page<AccountPurseVO> accountPage = new Page<>(1, 10, 2);
        accountPage.setRecords(List.of(first, second));
        when(accountPurseRepository.queryPurseUserPage(any(PurseUserPageQuery.class))).thenReturn(accountPage);
        when(rewardPlanSpi.sumIssuedInstallmentByAccounts(eq(PurseEnum.Type.BALANCE), anyList()))
                .thenReturn(Map.of(1L, Money.of("50")));
        when(rewardPlanSpiProvider.getIfAvailable()).thenReturn(rewardPlanSpi);
        AccountGroupVO account = new AccountGroupVO();
        account.setId(1L);
        account.setNickname("会员甲");
        account.setHead("head-1");
        when(accountApi.accounts(isNull(), anyList())).thenReturn(List.of(account));
        AccountPurseDomainImpl domain = domainWithProvider();
        PurseUserPageQuery query = new PurseUserPageQuery();
        query.setPurseType(PurseEnum.Type.BALANCE);
        query.setPageNo(1);
        query.setPageSize(10);

        Page<PurseUserVO> result = domain.queryPurseUserPage(query);

        assertEquals(2, result.getRecords().size());
        assertEquals(100.0, result.getRecords().get(0).getBalanceAmount().getAmount().doubleValue());
        assertEquals(50.0, result.getRecords().get(0).getSettledAmount().getAmount().doubleValue());
        assertEquals("会员甲", result.getRecords().get(0).getNickname());
        assertEquals("head-1", result.getRecords().get(0).getHead());
        assertEquals(0.0, result.getRecords().get(1).getSettledAmount().getAmount().doubleValue());
        assertNull(result.getRecords().get(1).getNickname());
    }

    @Test
    @DisplayName("用户列表: 昵称筛选解析账号ID, 无匹配返回空页")
    void userPageNicknameFilter() throws Exception {
        when(accountApi.queryMemberAccountIdsByNickname("甲")).thenReturn(List.of(1L));
        Page<AccountPurseVO> accountPage = new Page<>(1, 10, 1);
        AccountPurseVO account = new AccountPurseVO();
        account.setAccountId(1L);
        accountPage.setRecords(List.of(account));
        when(accountPurseRepository.queryPurseUserPage(any(PurseUserPageQuery.class))).thenReturn(accountPage);
        when(rewardPlanSpiProvider.getIfAvailable()).thenReturn(null);
        when(accountApi.accounts(isNull(), anyList())).thenReturn(List.of());
        AccountPurseDomainImpl domain = domainWithProvider();
        PurseUserPageQuery query = new PurseUserPageQuery();
        query.setPurseType(PurseEnum.Type.BALANCE);
        query.setNickname("甲");
        query.setPageNo(1);
        query.setPageSize(10);

        domain.queryPurseUserPage(query);

        org.mockito.ArgumentCaptor<PurseUserPageQuery> captor =
                org.mockito.ArgumentCaptor.forClass(PurseUserPageQuery.class);
        verify(accountPurseRepository).queryPurseUserPage(captor.capture());
        assertEquals(List.of(1L), captor.getValue().getAccountIdList());

        when(accountApi.queryMemberAccountIdsByNickname("不存在")).thenReturn(List.of());
        PurseUserPageQuery emptyQuery = new PurseUserPageQuery();
        emptyQuery.setPurseType(PurseEnum.Type.CCI_COIN);
        emptyQuery.setNickname("不存在");
        emptyQuery.setPageNo(1);
        emptyQuery.setPageSize(10);
        Page<PurseUserVO> empty = domain.queryPurseUserPage(emptyQuery);
        assertEquals(0L, empty.getTotal());
        verify(accountPurseRepository, never()).queryPurseUserPage(org.mockito.ArgumentMatchers.argThat(
                q -> q != null && q.getPurseType() == PurseEnum.Type.CCI_COIN));
    }

    private AccountPurseDomainImpl domainWithProvider() throws Exception {
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository,
                accountPurseAlterRecordAssembler, accountApi, withdrawRepository);
        Field field = AccountPurseDomainImpl.class.getDeclaredField("appMarketRewardPlanSpiProvider");
        field.setAccessible(true);
        field.set(domain, rewardPlanSpiProvider);
        return domain;
    }
}
