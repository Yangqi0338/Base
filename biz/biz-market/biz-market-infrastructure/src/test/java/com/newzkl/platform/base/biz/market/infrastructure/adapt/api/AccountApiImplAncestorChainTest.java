package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.InviteChainRpcQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code AccountApiImpl#ancestorChain} 邀请树链 port 测试
 *
 * <p>锁定: ①accountId 空→空集且不出站; ②正常透传 facade.inviteChain, 追代深度随入参</p>
 *
 * @author noah
 */
@DisplayName("AccountApi ancestorChain port")
class AccountApiImplAncestorChainTest {

    @Test
    @DisplayName("accountId 为空: 返回空集, 不出站调 facade")
    void nullAccountIdReturnsEmptyWithoutRpc() {
        AccountApiImpl api = new AccountApiImpl();
        AccountFacade facade = mock(AccountFacade.class);
        ReflectionTestUtils.setField(api, "accountFacade", facade);

        assertTrue(api.ancestorChain(null, 4).isEmpty());
        verifyNoInteractions(facade);
    }

    @Test
    @DisplayName("正常查询: 透传 facade.inviteChain, 账号ID与追代深度随入参, 结果原样返回")
    void delegatesToFacadeWithDepth() {
        AccountApiImpl api = new AccountApiImpl();
        AccountFacade facade = mock(AccountFacade.class);
        ReflectionTestUtils.setField(api, "accountFacade", facade);
        when(facade.inviteChain(any(InviteChainRpcQuery.class)))
                .thenReturn(List.of(500L, 400L));

        List<Long> chain = api.ancestorChain(9000L, 4);

        assertEquals(List.of(500L, 400L), chain);
        ArgumentCaptor<InviteChainRpcQuery> captor = ArgumentCaptor.forClass(InviteChainRpcQuery.class);
        verify(facade).inviteChain(captor.capture());
        assertEquals(9000L, captor.getValue().getDescendantAccountId());
        assertEquals(4, captor.getValue().getMaxDepth());
    }
}
