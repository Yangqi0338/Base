package com.newzkl.platform.base.biz.account.application.service.impl;

import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatVO;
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
import com.newzkl.platform.base.common.core.model.money.Money;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * 账号聚合详情会员关联门店回填测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账号聚合详情会员关联门店回填")
class AccountServiceImplAggDetailStoreTest {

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
    @DisplayName("会员详情回填默认关联门店ID与名称")
    void aggDetail_fillsDefaultStoreForMember() {
        AccountVO account = new AccountVO();
        account.setId(100L);
        account.setClient(AccountEnum.Client.USER);
        account.setIdentityList("1000");
        when(accountRepository.accountList(any(AccountQuery.class))).thenReturn(List.of(account));
        MemberVO member = new MemberVO();
        member.setId(100L);
        when(memberRepository.selectMemberByAccountIdList(List.of(100L))).thenReturn(List.of(member));
        when(permissionApi.findRoleCodeByAccountIdList(eq(AccountEnum.Client.USER), eq(List.of(100L))))
                .thenReturn(Map.of());
        StoreBriefVO store = new StoreBriefVO();
        store.setId(200L);
        store.setName("一号门店");
        when(storeApi.storeBriefByAccountIds(List.of(100L))).thenReturn(Map.of(100L, store));
        MemberDealStatVO dealStat = new MemberDealStatVO();
        dealStat.setCountDealNumber(3);
        dealStat.setCountDealAmount(Money.of(12345L));
        when(memberDealStatApi.memberDealStats(List.of(100L))).thenReturn(Map.of(100L, dealStat));

        AccountAggRes result = accountService.aggDetail(List.of(AccountEnum.Identity.MEMBER), 100L);

        assertEquals(200L, result.getMember().getStoreId());
        assertEquals("一号门店", result.getMember().getStoreName());
        assertEquals(3, result.getMember().getCountDealNumber());
        assertEquals(Money.of(12345L), result.getMember().getCountDealAmount());
    }
}
