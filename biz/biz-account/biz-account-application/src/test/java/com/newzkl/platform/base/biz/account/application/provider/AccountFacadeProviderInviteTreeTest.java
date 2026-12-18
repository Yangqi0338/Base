package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.domain.service.InviteTreeDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.facade.model.InviteChainRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteTeamCountRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteTreeBindRpcReq;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code AccountFacadeProvider} 邀请树三方法测试
 *
 * <p>锁定: ①bindInvite 透传 domain.bind 且返回 true; ②inviteChain 默认追溯 4 代/自定义深度截断;
 * ③inviteTeamCount 深度区间空值兜底与自定义区间透传</p>
 *
 * @author noah
 */
@DisplayName("邀请树 provider (bindInvite/inviteChain/inviteTeamCount)")
class AccountFacadeProviderInviteTreeTest {

    private static final Long INVITEE_ID = 9001L;
    private static final Long INVITER_ID = 1001L;

    private final InviteTreeDomain inviteTreeDomain = mock(InviteTreeDomain.class);
    private final AccountFacadeProvider provider = new AccountFacadeProvider(mock(AccountRepository.class),
            mock(MemberRepository.class), mock(AccountDomain.class), mock(ChannelClientDomain.class),
            mock(UserClientDomain.class), inviteTreeDomain);

    @Test
    @DisplayName("bindInvite: 入参透传 domain.bind, 成功返回 true")
    void bindInviteDelegatesToDomain() {
        assertTrue(provider.bindInvite(InviteTreeBindRpcReq.of(INVITEE_ID, INVITER_ID)));
        verify(inviteTreeDomain).bind(INVITEE_ID, INVITER_ID);
    }

    @Test
    @DisplayName("inviteChain: 追溯深度为空兜底 4 代")
    void inviteChainDefaultsToDepth4() {
        when(inviteTreeDomain.ancestors(INVITEE_ID, 4)).thenReturn(List.of(INVITER_ID));

        assertEquals(List.of(INVITER_ID), provider.inviteChain(InviteChainRpcQuery.of(INVITEE_ID)));
    }

    @Test
    @DisplayName("inviteChain: 自定义深度截断透传, 非法深度兜底 4 代")
    void inviteChainPassesCustomDepthAndFallsBackOnInvalid() {
        when(inviteTreeDomain.ancestors(INVITEE_ID, 2)).thenReturn(List.of(1001L, 1002L));
        when(inviteTreeDomain.ancestors(INVITEE_ID, 4)).thenReturn(List.of());

        assertEquals(List.of(1001L, 1002L), provider.inviteChain(InviteChainRpcQuery.of(INVITEE_ID, 2)));
        assertEquals(List.of(), provider.inviteChain(InviteChainRpcQuery.of(INVITEE_ID, 0)));
    }

    @Test
    @DisplayName("inviteTeamCount: 区间为空兜底 (1, 不限), 计数透传")
    void inviteTeamCountDefaultsToFullTeam() {
        when(inviteTreeDomain.countDescendants(INVITER_ID, 1, Integer.MAX_VALUE)).thenReturn(7L);

        assertEquals(7L, provider.inviteTeamCount(InviteTeamCountRpcQuery.of(INVITER_ID)));
    }

    @Test
    @DisplayName("inviteTeamCount: 自定义区间透传 (直推 1~1, 间推 2~上限)")
    void inviteTeamCountPassesCustomRange() {
        when(inviteTreeDomain.countDescendants(INVITER_ID, 1, 1)).thenReturn(3L);
        when(inviteTreeDomain.countDescendants(INVITER_ID, 2, 50)).thenReturn(4L);

        assertEquals(3L, provider.inviteTeamCount(InviteTeamCountRpcQuery.of(INVITER_ID, 1, 1)));
        assertEquals(4L, provider.inviteTeamCount(InviteTeamCountRpcQuery.of(INVITER_ID, 2, 50)));
    }

    @Test
    @DisplayName("inviteTeamCount: 非法下限兜底 1, 不取负区间")
    void inviteTeamCountFallsBackMinDepthOnInvalid() {
        when(inviteTreeDomain.countDescendants(INVITER_ID, 1, 10)).thenReturn(5L);

        assertEquals(5L, provider.inviteTeamCount(InviteTeamCountRpcQuery.of(INVITER_ID, 0, 10)));
    }
}
