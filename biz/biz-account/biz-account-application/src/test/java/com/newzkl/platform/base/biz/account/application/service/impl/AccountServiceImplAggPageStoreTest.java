package com.newzkl.platform.base.biz.account.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.PermissionApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreBriefVO;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.ChannelRepository;
import com.newzkl.platform.base.biz.account.domain.repository.EmpRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.model.assembler.AccountAssembler;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.res.AccountAggRes;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账号聚合分页会员关联门店回填测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账号聚合分页会员关联门店回填")
class AccountServiceImplAggPageStoreTest {

    @Mock
    private AccountDomain accountDomain;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountAssembler accountAssembler;

    @Mock
    private PermissionApi permissionApi;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private EmpRepository empRepository;

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private StoreApi storeApi;

    @Mock
    private MemberDealStatApi memberDealStatApi;

    @InjectMocks
    private AccountServiceImpl accountService;

    @Test
    @DisplayName("会员行批量回填关联门店ID与名称")
    void aggPage_fillsStoreInfoForMemberRows() {
        AccountVO account = new AccountVO();
        account.setId(100L);
        account.setClient(AccountEnum.Client.USER);
        account.setIdentityList("1000");
        account.setNickname("兮帅");
        Page<AccountVO> accountPage = new Page<>(1, 10);
        accountPage.setRecords(List.of(account));
        accountPage.setTotal(1);
        when(accountRepository.accountPage(any(AccountQuery.class))).thenReturn(accountPage);
        MemberVO member = new MemberVO();
        member.setId(100L);
        when(memberRepository.selectMemberByAccountIdList(List.of(100L))).thenReturn(List.of(member));
        when(permissionApi.findRoleCodeByAccountIdList(eq(AccountEnum.Client.USER), eq(List.of(100L))))
                .thenReturn(Map.of());
        StoreBriefVO store = new StoreBriefVO();
        store.setId(200L);
        store.setName("一号门店");
        when(storeApi.storeBriefByAccountIds(List.of(100L))).thenReturn(Map.of(100L, store));

        AccountQuery query = new AccountQuery();
        query.setIdentity(AccountEnum.Identity.MEMBER);
        Page<AccountAggRes> result = accountService.aggPage(query);

        assertEquals(1, result.getRecords().size());
        assertEquals(200L, result.getRecords().getFirst().getMember().getStoreId());
        assertEquals("一号门店", result.getRecords().getFirst().getMember().getStoreName());
        assertNull(result.getRecords().getFirst().getMember().getCountDealNumber());
        assertNull(result.getRecords().getFirst().getMember().getCountDealAmount());
        verify(storeApi).storeBriefByAccountIds(List.of(100L));
        verify(memberDealStatApi, never()).memberDealStats(anyList());
    }

    @Test
    @DisplayName("非会员行不查询关联门店且字段为空")
    void aggPage_skipsStoreQueryForNonMemberRows() {
        AccountVO account = new AccountVO();
        account.setId(101L);
        account.setClient(AccountEnum.Client.CHANNEL);
        account.setIdentityList("1002");
        account.setNickname("渠道商");
        Page<AccountVO> accountPage = new Page<>(1, 10);
        accountPage.setRecords(List.of(account));
        accountPage.setTotal(1);
        when(accountRepository.accountPage(any(AccountQuery.class))).thenReturn(accountPage);
        when(channelRepository.listByIdList(List.of(101L))).thenReturn(List.of());
        when(permissionApi.findRoleCodeByAccountIdList(eq(AccountEnum.Client.CHANNEL), eq(List.of(101L))))
                .thenReturn(Map.of());

        AccountQuery query = new AccountQuery();
        query.setIdentity(AccountEnum.Identity.CHANNEL);
        Page<AccountAggRes> result = accountService.aggPage(query);

        assertEquals(1, result.getRecords().size());
        assertNull(result.getRecords().getFirst().getMember());
        verify(storeApi, never()).storeBriefByAccountIds(anyList());
    }
}
