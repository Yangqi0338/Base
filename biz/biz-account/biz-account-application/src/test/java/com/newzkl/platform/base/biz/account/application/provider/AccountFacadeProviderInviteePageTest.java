package com.newzkl.platform.base.biz.account.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcVO;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code AccountFacadeProvider#inviteePage} 被邀账号分页测试
 *
 * <p>锁定: ①直邀/间推口径分流; ②分页参数空值兜底;
 * ③手机号脱敏出参, 明文不出域; ④total 同口径透传; ⑤当页账号直邀人数回填</p>
 *
 * @author noah
 */
@DisplayName("被邀账号分页 provider")
class AccountFacadeProviderInviteePageTest {

    private static final Long INVITER_ID = 1001L;

    private AccountRepository accountRepository = mock(AccountRepository.class);
    private AccountFacadeProvider provider = new AccountFacadeProvider(accountRepository,
            mock(MemberRepository.class), mock(AccountDomain.class),
            mock(ChannelClientDomain.class), mock(UserClientDomain.class));

    @BeforeEach
    void stubCountMapDefault() {
        lenient().when(accountRepository.inviteeCountMap(any())).thenReturn(Map.of());
    }

    private AccountVO invitee(Long id, String nickname, String phone) {
        AccountVO vo = new AccountVO();
        vo.setId(id);
        vo.setNickname(nickname);
        vo.setPhone(phone);
        return vo;
    }

    @Test
    @DisplayName("分页参数齐全: 条件带邀请人ID, total 与脱敏手机号回填")
    void pageMapsMaskedPhoneAndTotal() {
        Page<AccountVO> page = new Page<>(1, 10, 2);
        page.setRecords(List.of(invitee(9001L, "用户甲", "15112345678"), invitee(9002L, "用户乙", "")));
        when(accountRepository.accountPage(any(AccountQuery.class))).thenReturn(page);

        InviteePageRpcVO res = provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, 1, 10));

        ArgumentCaptor<AccountQuery> captor = ArgumentCaptor.forClass(AccountQuery.class);
        verify(accountRepository).accountPage(captor.capture());
        assertEquals(List.of(INVITER_ID), captor.getValue().getInviteAccountIdList());
        assertEquals(2L, res.getTotal());
        assertEquals("151****5678", res.getList().get(0).getMaskedPhone());
        assertEquals("", res.getList().get(1).getMaskedPhone());
        assertEquals("用户甲", res.getList().get(0).getNickname());
    }

    @Test
    @DisplayName("分页参数为空: 兜底第 1 页每页 10 条, 按创建时间倒序")
    void pageDefaultsWhenParamsBlank() {
        Page<AccountVO> page = new Page<>(1, 10, 0);
        page.setRecords(List.of());
        when(accountRepository.accountPage(any(AccountQuery.class))).thenReturn(page);

        provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, null, null));

        ArgumentCaptor<AccountQuery> captor = ArgumentCaptor.forClass(AccountQuery.class);
        verify(accountRepository).accountPage(captor.capture());
        assertEquals(1, captor.getValue().getPageNo());
        assertEquals(10, captor.getValue().getPageSize());
        assertEquals(List.of("create_time"), captor.getValue().getSortField());
        assertEquals(List.of("DESC"), captor.getValue().getSortMode());
    }

    @Test
    @DisplayName("邀请时间为空: 不补默认值, 原样回 null")
    void inviteTimeStaysNullWhenAbsent() {
        Page<AccountVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(invitee(9001L, "用户甲", null)));
        when(accountRepository.accountPage(any(AccountQuery.class))).thenReturn(page);

        InviteePageRpcVO res = provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, 1, 10));

        assertEquals("", res.getList().get(0).getMaskedPhone());
        assertNull(res.getList().get(0).getInviteTime());
    }

    @Test
    @DisplayName("间推口径: secondLevel=true 改走二级间推查询条件, 不带直邀条件")
    void secondLevelQuerySwitchesCondition() {
        Page<AccountVO> page = new Page<>(1, 10, 0);
        page.setRecords(List.of());
        when(accountRepository.accountPage(any(AccountQuery.class))).thenReturn(page);

        provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, 1, 10, Boolean.TRUE));

        ArgumentCaptor<AccountQuery> captor = ArgumentCaptor.forClass(AccountQuery.class);
        verify(accountRepository).accountPage(captor.capture());
        assertEquals(INVITER_ID, captor.getValue().getSecondLevelInviterAccountId());
        assertNull(captor.getValue().getInviteAccountIdList());
    }

    @Test
    @DisplayName("直邀人数回填: 当页账号批量分组统计, 未命中补 0")
    void inviteeCountFilledFromBatchCount() {
        Page<AccountVO> page = new Page<>(1, 10, 2);
        page.setRecords(List.of(invitee(9001L, "用户甲", "15112345678"), invitee(9002L, "用户乙", "")));
        when(accountRepository.accountPage(any(AccountQuery.class))).thenReturn(page);
        when(accountRepository.inviteeCountMap(List.of(9001L, 9002L)))
                .thenReturn(Map.of(9001L, 3L));

        InviteePageRpcVO res = provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, 1, 10));

        assertEquals(3L, res.getList().get(0).getInviteeCount());
        assertEquals(0L, res.getList().get(1).getInviteeCount());
    }
}
