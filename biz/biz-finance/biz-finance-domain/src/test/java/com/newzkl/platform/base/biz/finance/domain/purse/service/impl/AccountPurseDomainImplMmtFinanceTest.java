package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.dto.PurseAggregateDTO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MMT 财务账户域查询")
class AccountPurseDomainImplMmtFinanceTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;
    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;
    @Mock
    private AccountApi accountApi;
    @Mock
    private WithdrawRepository withdrawRepository;

    @Test
    @DisplayName("聚合: 采购金返回当前余额与累计入账")
    void queryPurseAggregatePurchase() {
        PurseAggregateDTO dto = new PurseAggregateDTO();
        dto.setAmount(Money.of("300"));
        dto.setTotalAmount(Money.of("400"));
        when(accountPurseRepository.sumPurseAggregate(PurseEnum.Type.PURCHASE)).thenReturn(dto);
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository,
                accountPurseAlterRecordAssembler, accountApi, withdrawRepository);

        PurseAggregateDTO result = domain.queryPurseAggregate(PurseEnum.Type.PURCHASE);

        assertEquals(300.0, result.getAmount().getAmount().doubleValue());
        assertEquals(400.0, result.getTotalAmount().getAmount().doubleValue());
    }

    @Test
    @DisplayName("聚合: 一期 CCI 科目不允许")
    void queryPurseAggregateRejectsCci() {
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository,
                accountPurseAlterRecordAssembler, accountApi, withdrawRepository);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> domain.queryPurseAggregate(PurseEnum.Type.CCI));

        assertEquals("参数异常:MMT 钱包汇总仅支持采购金、商品席位、结算账户、余额与CCI币科目", exception.getMessage());
    }

    @Test
    @DisplayName("动账记录: 当前页批量回填账户名称与头像")
    void alterRecordsFillAccountName() {
        AccountPurseAlterRecordVO first = new AccountPurseAlterRecordVO();
        first.setAccountId(1L);
        first.setPurseType(PurseEnum.Type.PURCHASE);
        AccountPurseAlterRecordVO second = new AccountPurseAlterRecordVO();
        second.setAccountId(2L);
        second.setPurseType(PurseEnum.Type.PURCHASE);
        Page<AccountPurseAlterRecordVO> page = new Page<>();
        page.setRecords(List.of(first, second));
        when(accountPurseRepository.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class)))
                .thenReturn(page);
        AccountGroupVO account = new AccountGroupVO();
        account.setId(1L);
        account.setNickname("渠道商甲");
        account.setHead("head-1");
        when(accountApi.accounts(isNull(), anyList())).thenReturn(List.of(account));
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository,
                accountPurseAlterRecordAssembler, accountApi, withdrawRepository);

        Page<AccountPurseAlterRecordVO> result =
                domain.queryAccountPurseAlterRecordsWithAccountName(new AccountPurseAlterRecordQuery());

        assertEquals("渠道商甲", result.getRecords().get(0).getAccountName());
        assertEquals("head-1", result.getRecords().get(0).getAccountHead());
        assertNull(result.getRecords().get(1).getAccountName());
        assertNull(result.getRecords().get(1).getAccountHead());
    }

    @Test
    @DisplayName("动账记录: 账号域查询失败时账户名称与头像降级为空")
    void alterRecordsDegradeAccountInfoOnAccountError() {
        AccountPurseAlterRecordVO record = new AccountPurseAlterRecordVO();
        record.setAccountId(1L);
        record.setPurseType(PurseEnum.Type.PURCHASE);
        Page<AccountPurseAlterRecordVO> page = new Page<>();
        page.setRecords(List.of(record));
        when(accountPurseRepository.queryAccountPurseAlterRecords(any(AccountPurseAlterRecordQuery.class)))
                .thenReturn(page);
        when(accountApi.accounts(isNull(), anyList())).thenThrow(new RuntimeException("account down"));
        AccountPurseDomainImpl domain = new AccountPurseDomainImpl(accountPurseRepository,
                accountPurseAlterRecordAssembler, accountApi, withdrawRepository);

        Page<AccountPurseAlterRecordVO> result =
                domain.queryAccountPurseAlterRecordsWithAccountName(new AccountPurseAlterRecordQuery());

        assertNull(result.getRecords().get(0).getAccountName());
        assertNull(result.getRecords().get(0).getAccountHead());
    }
}
