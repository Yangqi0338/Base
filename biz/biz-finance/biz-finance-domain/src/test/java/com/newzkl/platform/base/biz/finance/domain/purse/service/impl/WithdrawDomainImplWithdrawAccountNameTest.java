package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseRollOutAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.TripartiteWithdrawRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.WithdrawRecordVO;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("提现记录账户名称回填")
class WithdrawDomainImplWithdrawAccountNameTest {

    @Mock
    private WithdrawRepository withdrawRepository;
    @Mock
    private AccountPurseRollOutAssembler rollOutAssembler;
    @Mock
    private AccountPurseDomain accountPurseDomain;
    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private TripartitePurseDomain tripartitePurseDomain;
    @Mock
    private AccountApi accountApi;

    @Test
    @DisplayName("提现记录: 按账号批量回填账户名称与头像")
    void withdrawRecordsFillAccountName() {
        WithdrawRecordVO record = new WithdrawRecordVO();
        record.setAccountId(7L);
        Page<WithdrawRecordVO> page = new Page<>();
        page.setRecords(List.of(record));
        when(withdrawRepository.queryTripartiteWithdrawRecordList(any(TripartiteWithdrawRecordQuery.class)))
                .thenReturn(page);
        AccountGroupVO account = new AccountGroupVO();
        account.setId(7L);
        account.setNickname("会员乙");
        account.setHead("head-7");
        when(accountApi.accounts(isNull(), anyList())).thenReturn(List.of(account));
        WithdrawDomainImpl domain = new WithdrawDomainImpl(withdrawRepository, rollOutAssembler,
                accountPurseDomain, accountPurseConfigDomain, tripartitePurseDomain, accountApi);

        Page<WithdrawRecordVO> result = domain.queryTripartiteWithdrawRecordList(new TripartiteWithdrawRecordQuery());

        assertEquals("会员乙", result.getRecords().get(0).getAccountName());
        assertEquals("head-7", result.getRecords().get(0).getAccountHead());
    }

    @Test
    @DisplayName("转出申请列表: 回填申请人昵称与头像")
    void rollOutApplyPageFillsApplicantInfo() {
        RollOutApplyVO record = new RollOutApplyVO();
        record.setId(1L);
        record.setCreatorId(7L);
        Page<RollOutApplyVO> page = new Page<>();
        page.setRecords(List.of(record));
        when(withdrawRepository.queryRollOutApplyPage(any(RollOutApplyQuery.class))).thenReturn(page);
        AccountGroupVO account = new AccountGroupVO();
        account.setId(7L);
        account.setNickname("会员甲");
        account.setHead("head-7");
        when(accountApi.accounts(isNull(), anyList())).thenReturn(List.of(account));
        WithdrawDomainImpl domain = new WithdrawDomainImpl(withdrawRepository, rollOutAssembler,
                accountPurseDomain, accountPurseConfigDomain, tripartitePurseDomain, accountApi);

        Page<RollOutApplyVO> result = domain.queryRollOutApplyPageWithApplicant(new RollOutApplyQuery());

        assertEquals("会员甲", result.getRecords().get(0).getApplicantNickname());
        assertEquals("head-7", result.getRecords().get(0).getApplicantHead());
    }

    @Test
    @DisplayName("转出申请详情: 回填申请人昵称与头像")
    void rollOutApplyDetailFillsApplicantInfo() {
        RollOutApplyVO detail = new RollOutApplyVO();
        detail.setId(1L);
        detail.setCreatorId(7L);
        when(withdrawRepository.rollOutApplyDetail(1L)).thenReturn(detail);
        AccountGroupVO account = new AccountGroupVO();
        account.setId(7L);
        account.setNickname("会员甲");
        account.setHead("head-7");
        when(accountApi.accounts(isNull(), anyList())).thenReturn(List.of(account));
        WithdrawDomainImpl domain = new WithdrawDomainImpl(withdrawRepository, rollOutAssembler,
                accountPurseDomain, accountPurseConfigDomain, tripartitePurseDomain, accountApi);

        RollOutApplyVO result = domain.queryRollOutApplyDetailWithApplicant(1L);

        assertEquals("会员甲", result.getApplicantNickname());
        assertEquals("head-7", result.getApplicantHead());
    }
}
