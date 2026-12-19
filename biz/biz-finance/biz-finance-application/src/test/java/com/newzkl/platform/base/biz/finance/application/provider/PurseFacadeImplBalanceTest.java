package com.newzkl.platform.base.biz.finance.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseUserRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseUserRpcVO;
import com.newzkl.platform.base.biz.finance.model.purse.dto.PurseAggregateDTO;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseUserPageQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PurseUserVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("余额与CCI币 Facade 查询")
class PurseFacadeImplBalanceTest {

    @Mock
    private AccountPurseDomain accountPurseDomain;
    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private PurseService purseService;
    @Mock
    private TripartitePurseDomain tripartitePurseDomain;
    @Mock
    private WithdrawDomain withdrawDomain;

    @InjectMocks
    private PurseFacadeImpl purseFacade;

    @Test
    @DisplayName("汇总: 透传待入账金额")
    void aggregateTransfersPendingAmount() {
        PurseAggregateDTO dto = new PurseAggregateDTO();
        dto.setAmount(Money.of("999"));
        dto.setTotalAmount(Money.of("1200"));
        dto.setPendingEntryAmount(Money.of("9999"));
        when(accountPurseDomain.queryPurseAggregate(PurseEnum.Type.BALANCE)).thenReturn(dto);
        PurseAggregateRpcQuery query = new PurseAggregateRpcQuery();
        query.setPurseType(PurseEnum.Type.BALANCE);

        PurseAggregateRpcVO result = purseFacade.queryPurseAggregate(query);

        assertEquals(999.0, result.getAmount().getAmount().doubleValue());
        assertEquals(9999.0, result.getPendingEntryAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("用户列表: 映射筛选条件与行字段")
    void userPageMapsFields() {
        PurseUserVO row = new PurseUserVO();
        row.setAccountId(7L);
        row.setNickname("会员乙");
        row.setHead("head-7");
        row.setSettledAmount(Money.of("88"));
        row.setBalanceAmount(Money.of("99"));
        Page<PurseUserVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(row));
        when(accountPurseDomain.queryPurseUserPage(any(PurseUserPageQuery.class))).thenReturn(page);
        PurseUserRpcQuery query = new PurseUserRpcQuery();
        query.setPurseType(PurseEnum.Type.BALANCE);
        query.setAccountId(7L);
        query.setNickname("乙");
        query.setPageNo(1);
        query.setPageSize(10);

        Page<PurseUserRpcVO> result = purseFacade.queryPurseUserPage(query);

        ArgumentCaptor<PurseUserPageQuery> captor = ArgumentCaptor.forClass(PurseUserPageQuery.class);
        verify(accountPurseDomain).queryPurseUserPage(captor.capture());
        assertEquals(PurseEnum.Type.BALANCE, captor.getValue().getPurseType());
        assertEquals(7L, captor.getValue().getAccountId());
        assertEquals("乙", captor.getValue().getNickname());
        assertEquals("会员乙", result.getRecords().get(0).getNickname());
        assertEquals(88.0, result.getRecords().get(0).getSettledAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("单账户查询: 透传二期金额字段")
    void accountPurseMapsPhaseTwoFields() {
        com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO row =
                new com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO();
        row.setAccountId(7L);
        row.setPurseType(PurseEnum.Type.BALANCE);
        row.setAmount(Money.of("100"));
        row.setTotalAmount(Money.of("200"));
        row.setPendingEntryAmount(Money.of("30"));
        row.setWithdrawAuditingAmount(Money.of("40"));
        row.setWithdrawPassedAmount(Money.of("50"));
        row.setUsedAmount(Money.of("60"));
        when(accountPurseDomain.queryAccountPurse(any(com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery.class)))
                .thenReturn(List.of(row));
        com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery query =
                new com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery();
        query.setAccountIdList(List.of(7L));
        query.setIdentity(com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity.MEMBER);

        List<com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO> result =
                purseFacade.queryAccountPurse(query);

        assertEquals(1, result.size());
        assertEquals(30.0, result.get(0).getPendingEntryAmount().getAmount().doubleValue());
        assertEquals(40.0, result.get(0).getWithdrawAuditingAmount().getAmount().doubleValue());
        assertEquals(50.0, result.get(0).getWithdrawPassedAmount().getAmount().doubleValue());
        assertEquals(60.0, result.get(0).getUsedAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("用户列表: 非余额/CCI科目拒绝")
    void userPageRejectsUnsupportedPurse() {
        PurseUserRpcQuery query = new PurseUserRpcQuery();
        query.setPurseType(PurseEnum.Type.CCI);

        assertThrows(BusinessException.class, () -> purseFacade.queryPurseUserPage(query));
    }
}
