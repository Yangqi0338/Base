package com.newzkl.platform.base.biz.account.domain.service.impl;

import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatVO;
import com.newzkl.platform.base.biz.account.domain.adapt.api.SmsApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreBriefVO;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.model.assembler.AccountAssembler;
import com.newzkl.platform.base.biz.account.model.assembler.identity.MemberAssembler;
import com.newzkl.platform.base.biz.account.model.res.MemberRes;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

/**
 * 会员详情默认门店回填测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员详情默认门店回填")
class UserClientDomainImplMemberDetailStoreTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountAssembler accountAssembler;

    @Mock
    private MemberAssembler memberAssembler;

    @Mock
    private AccountDomain accountDomain;

    @Mock
    private SmsApi smsApi;

    @Mock
    private StoreApi storeApi;

    @Mock
    private MemberDealStatApi memberDealStatApi;

    @InjectMocks
    private UserClientDomainImpl userClientDomain;

    @Test
    @DisplayName("详情回填默认关联门店ID与名称")
    void memberDetail_fillsDefaultStore() {
        MemberVO member = new MemberVO();
        member.setId(100L);
        when(memberRepository.member(100L)).thenReturn(member);
        MemberRes res = new MemberRes();
        when(memberAssembler.vo2Res(member)).thenReturn(res);
        when(accountDomain.account(AccountEnum.Client.USER, 100L)).thenReturn(new AccountVO());
        StoreBriefVO store = new StoreBriefVO();
        store.setId(200L);
        store.setName("一号门店");
        when(storeApi.storeBriefByAccountIds(List.of(100L))).thenReturn(Map.of(100L, store));
        MemberDealStatVO dealStat = new MemberDealStatVO();
        dealStat.setCountDealNumber(3);
        dealStat.setCountDealAmount(Money.of(12345L));
        when(memberDealStatApi.memberDealStats(List.of(100L))).thenReturn(Map.of(100L, dealStat));

        MemberRes result = userClientDomain.memberDetail(100L);

        assertEquals(200L, result.getStoreId());
        assertEquals("一号门店", result.getStoreName());
        assertEquals(3, result.getCountDealNumber());
        assertEquals(Money.of(12345L), result.getCountDealAmount());
    }

    @Test
    @DisplayName("无默认关联门店时门店字段为空")
    void memberDetail_leavesStoreEmptyWhenNoDefaultStore() {
        MemberVO member = new MemberVO();
        member.setId(100L);
        when(memberRepository.member(100L)).thenReturn(member);
        MemberRes res = new MemberRes();
        when(memberAssembler.vo2Res(member)).thenReturn(res);
        when(accountDomain.account(AccountEnum.Client.USER, 100L)).thenReturn(new AccountVO());
        when(storeApi.storeBriefByAccountIds(List.of(100L))).thenReturn(Map.of());
        when(memberDealStatApi.memberDealStats(List.of(100L))).thenReturn(Map.of());

        MemberRes result = userClientDomain.memberDetail(100L);

        assertNull(result.getStoreId());
        assertNull(result.getStoreName());
        assertEquals(0, result.getCountDealNumber());
        assertEquals(Money.ZERO, result.getCountDealAmount());
    }
}
