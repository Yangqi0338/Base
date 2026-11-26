package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.domain.service.InviteTreeDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcVO;
import com.newzkl.platform.base.biz.account.model.invitetree.dto.InviteTreeDTO;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code AccountFacadeProvider#inviteePage} 被邀账号分页测试 (树读路径)
 *
 * <p>锁定: ①直推/间推口径分流 (depth 1/2); ②total 与分页同树查询口径;
 * ③手机号脱敏出参, 明文不出域; ④USER 端行优先装配展示信息;
 * ⑤inviteTime 取树边绑定时间; ⑥当页账号直推人数按 depth=1 批量分组回填;
 * ⑦无树账号返回空页 (total=0, list 非null)</p>
 *
 * @author noah
 */
@DisplayName("被邀账号分页 provider (树读路径)")
class AccountFacadeProviderInviteePageTest {

    private static final Long INVITER_ID = 1001L;
    private static final Long INVITEE_ID = 9001L;
    private static final LocalDateTime BIND_TIME = LocalDateTime.of(2026, 11, 26, 10, 0);

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final InviteTreeDomain inviteTreeDomain = mock(InviteTreeDomain.class);
    private final AccountFacadeProvider provider = new AccountFacadeProvider(accountRepository,
            mock(MemberRepository.class), mock(AccountDomain.class),
            mock(ChannelClientDomain.class), mock(UserClientDomain.class),
            inviteTreeDomain);

    private AccountVO invitee(Long id, String nickname, String phone) {
        return invitee(id, nickname, phone, AccountEnum.Client.USER);
    }

    private AccountVO invitee(Long id, String nickname, String phone, AccountEnum.Client client) {
        AccountVO vo = new AccountVO();
        vo.setId(id);
        vo.setNickname(nickname);
        vo.setPhone(phone);
        vo.setClient(client);
        return vo;
    }

    private InviteTreeDTO edge(Long descendantId) {
        return InviteTreeDTO.builder().ancestorId(INVITER_ID).descendantId(descendantId)
                .depth(1).createTime(BIND_TIME).build();
    }

    @Test
    @DisplayName("直推口径: depth=1 查树, total 同口径, 手机号脱敏, 邀请时间取绑定时间")
    void directDepthQueriesTreeAndMasksPhone() {
        when(inviteTreeDomain.countDescendants(INVITER_ID, 1, 1)).thenReturn(2L);
        when(inviteTreeDomain.pageDescendants(INVITER_ID, 1, 1, 1, 10)).thenReturn(List.of(
                edge(INVITEE_ID), edge(9002L)));
        when(accountRepository.accountList(any(AccountQuery.class))).thenReturn(List.of(
                invitee(INVITEE_ID, "用户甲", "15112345678"), invitee(9002L, "用户乙", "")));

        InviteePageRpcVO res = provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, 1, 10));

        assertEquals(2L, res.getTotal());
        assertEquals(INVITEE_ID, res.getList().get(0).getAccountId());
        assertEquals("151****5678", res.getList().get(0).getMaskedPhone());
        assertEquals("", res.getList().get(1).getMaskedPhone());
        assertEquals("用户甲", res.getList().get(0).getNickname());
        assertEquals(BIND_TIME, res.getList().get(0).getInviteTime());
    }

    @Test
    @DisplayName("间推口径: secondLevel=true 改查树 depth=2")
    void secondLevelQueriesDepth2() {
        when(inviteTreeDomain.countDescendants(INVITER_ID, 2, 2)).thenReturn(0L);
        when(inviteTreeDomain.pageDescendants(INVITER_ID, 2, 2, 1, 10)).thenReturn(List.of());

        InviteePageRpcVO res = provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, 1, 10, Boolean.TRUE));

        assertEquals(0L, res.getTotal());
        assertEquals(List.of(), res.getList());
        verifyNoInteractions(accountRepository);
    }

    @Test
    @DisplayName("分页参数为空: 兜底第 1 页每页 10 条透传树查询")
    void pageDefaultsWhenParamsBlank() {
        when(inviteTreeDomain.countDescendants(INVITER_ID, 1, 1)).thenReturn(0L);
        when(inviteTreeDomain.pageDescendants(INVITER_ID, 1, 1, null, null)).thenReturn(List.of());

        provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, null, null));

        verify(inviteTreeDomain).pageDescendants(INVITER_ID, 1, 1, null, null);
    }

    @Test
    @DisplayName("USER 端行优先: 同账号多端行时取 USER 行展示信息")
    void prefersUserClientRowForDisplay() {
        when(inviteTreeDomain.countDescendants(INVITER_ID, 1, 1)).thenReturn(1L);
        when(inviteTreeDomain.pageDescendants(INVITER_ID, 1, 1, 1, 10)).thenReturn(List.of(edge(INVITEE_ID)));
        when(accountRepository.accountList(any(AccountQuery.class))).thenReturn(List.of(
                invitee(INVITEE_ID, "渠道行", "", AccountEnum.Client.CHANNEL),
                invitee(INVITEE_ID, "会员行", "15112345678", AccountEnum.Client.USER)));

        InviteePageRpcVO res = provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, 1, 10));

        assertEquals("会员行", res.getList().get(0).getNickname());
        assertEquals("151****5678", res.getList().get(0).getMaskedPhone());
    }

    @Test
    @DisplayName("直推人数回填: depth=1 批量分组统计, 未命中补 0")
    void inviteeCountFilledFromTreeGroupCount() {
        when(inviteTreeDomain.countDescendants(INVITER_ID, 1, 1)).thenReturn(2L);
        when(inviteTreeDomain.pageDescendants(INVITER_ID, 1, 1, 1, 10)).thenReturn(List.of(
                edge(INVITEE_ID), edge(9002L)));
        when(accountRepository.accountList(any(AccountQuery.class))).thenReturn(List.of(
                invitee(INVITEE_ID, "用户甲", "15112345678"), invitee(9002L, "用户乙", "")));
        when(inviteTreeDomain.directInviteeCounts(List.of(INVITEE_ID, 9002L), 1))
                .thenReturn(Map.of(INVITEE_ID, 3L));

        InviteePageRpcVO res = provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, 1, 10));

        assertEquals(3L, res.getList().get(0).getInviteeCount());
        assertEquals(0L, res.getList().get(1).getInviteeCount());
    }

    @Test
    @DisplayName("无树账号 (存量口径): total 0 列表空非 null, 不查账号信息")
    void noTreeAccountReturnsEmptyPage() {
        when(inviteTreeDomain.countDescendants(INVITER_ID, 1, 1)).thenReturn(0L);
        when(inviteTreeDomain.pageDescendants(INVITER_ID, 1, 1, 1, 10)).thenReturn(List.of());

        InviteePageRpcVO res = provider.inviteePage(InviteePageRpcQuery.of(INVITER_ID, 1, 10));

        assertEquals(0L, res.getTotal());
        assertEquals(List.of(), res.getList());
        verifyNoInteractions(accountRepository);
    }

    @Test
    @DisplayName("邀请人为空: 树查询短路返回空页")
    void nullInviterReturnsEmptyPage() {
        when(inviteTreeDomain.countDescendants(null, 1, 1)).thenReturn(0L);
        when(inviteTreeDomain.pageDescendants(null, 1, 1, 1, 10)).thenReturn(List.of());

        InviteePageRpcVO res = provider.inviteePage(InviteePageRpcQuery.of(null, 1, 10));

        assertEquals(0L, res.getTotal());
        assertEquals(List.of(), res.getList());
    }
}
