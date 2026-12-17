package com.newzkl.platform.base.biz.user.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.InviteChainRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteTeamCountRpcQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code AccountTeamApiImpl} 团队树口径 port 测试
 *
 * <p>锁定: ①directCount 走树计数 (1,1); ②indirectCount 走 (2, 不限);
 * ③inviterAccountId 取树链 depth=1 首项, 无链 null 且不出站</p>
 *
 * @author noah
 */
@DisplayName("AccountTeamApi 树口径 port")
class AccountTeamApiImplTreeCountTest {

    private static final Long ACCOUNT_ID = 1001L;

    @Test
    @DisplayName("directCount: 深度区间 (1,1) 透传 facade.inviteTeamCount")
    void directCountUsesDepth1() {
        AccountTeamApiImpl api = new AccountTeamApiImpl();
        AccountFacade facade = mock(AccountFacade.class);
        ReflectionTestUtils.setField(api, "accountFacade", facade);
        when(facade.inviteTeamCount(any(InviteTeamCountRpcQuery.class))).thenReturn(3L);

        assertEquals(3L, api.directCount(ACCOUNT_ID));

        ArgumentCaptor<InviteTeamCountRpcQuery> captor = ArgumentCaptor.forClass(InviteTeamCountRpcQuery.class);
        verify(facade).inviteTeamCount(captor.capture());
        assertEquals(ACCOUNT_ID, captor.getValue().getAncestorAccountId());
        assertEquals(1, captor.getValue().getMinDepth());
        assertEquals(1, captor.getValue().getMaxDepth());
    }

    @Test
    @DisplayName("indirectCount: 深度区间 (2, 不限) 透传 facade.inviteTeamCount")
    void indirectCountUsesDepth2OpenEnd() {
        AccountTeamApiImpl api = new AccountTeamApiImpl();
        AccountFacade facade = mock(AccountFacade.class);
        ReflectionTestUtils.setField(api, "accountFacade", facade);
        when(facade.inviteTeamCount(any(InviteTeamCountRpcQuery.class))).thenReturn(7L);

        assertEquals(7L, api.indirectCount(ACCOUNT_ID));

        ArgumentCaptor<InviteTeamCountRpcQuery> captor = ArgumentCaptor.forClass(InviteTeamCountRpcQuery.class);
        verify(facade).inviteTeamCount(captor.capture());
        assertEquals(2, captor.getValue().getMinDepth());
        assertNull(captor.getValue().getMaxDepth());
    }

    @Test
    @DisplayName("inviterAccountId: 树链 depth=1 首项为直接邀请人")
    void inviterAccountIdTakesChainHead() {
        AccountTeamApiImpl api = new AccountTeamApiImpl();
        AccountFacade facade = mock(AccountFacade.class);
        ReflectionTestUtils.setField(api, "accountFacade", facade);
        when(facade.inviteChain(any(InviteChainRpcQuery.class))).thenReturn(List.of(2002L));

        assertEquals(2002L, api.inviterAccountId(ACCOUNT_ID));

        ArgumentCaptor<InviteChainRpcQuery> captor = ArgumentCaptor.forClass(InviteChainRpcQuery.class);
        verify(facade).inviteChain(captor.capture());
        assertEquals(ACCOUNT_ID, captor.getValue().getDescendantAccountId());
        assertEquals(1, captor.getValue().getMaxDepth());
    }

    @Test
    @DisplayName("inviterAccountId: 无链返回 null, 入参为空不出站")
    void inviterAccountIdNullWithoutChain() {
        AccountTeamApiImpl api = new AccountTeamApiImpl();
        AccountFacade facade = mock(AccountFacade.class);
        ReflectionTestUtils.setField(api, "accountFacade", facade);
        when(facade.inviteChain(any(InviteChainRpcQuery.class))).thenReturn(List.of());

        assertNull(api.inviterAccountId(ACCOUNT_ID));
        assertNull(api.inviterAccountId(null));
    }
}
