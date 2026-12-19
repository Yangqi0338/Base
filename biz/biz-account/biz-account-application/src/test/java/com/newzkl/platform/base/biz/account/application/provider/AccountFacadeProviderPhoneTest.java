package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.domain.service.InviteTreeDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountPhoneRpcQuery;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账号 Facade 手机号查询与最近登录返回测试
 */
@DisplayName("账号 Facade - 手机号查询与最近登录")
class AccountFacadeProviderPhoneTest {

    @Test
    @DisplayName("按手机号跨端查询账号ID并返回账户结果")
    void queryAccountIdsByPhone_queriesAcrossClients() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        AccountFacadeProvider provider = provider(accountRepository);
        when(accountRepository.findIdList(any(AccountQuery.class))).thenReturn(List.of(100L, 200L));

        List<Long> ids = provider.queryAccountIdsByPhone(AccountPhoneRpcQuery.of("15000009981"));

        assertEquals(List.of(100L, 200L), ids);
        ArgumentCaptor<AccountQuery> queryCaptor = ArgumentCaptor.forClass(AccountQuery.class);
        verify(accountRepository).findIdList(queryCaptor.capture());
        assertEquals("15000009981", queryCaptor.getValue().getPhone());
        assertNull(queryCaptor.getValue().getClient());
    }

    @Test
    @DisplayName("按手机号带端查询时透传所属端")
    void queryAccountIdsByPhone_passesClientWhenProvided() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        AccountFacadeProvider provider = provider(accountRepository);
        when(accountRepository.findIdList(any(AccountQuery.class))).thenReturn(List.of(300L));

        provider.queryAccountIdsByPhone(AccountPhoneRpcQuery.of("15000009981", AccountEnum.Client.CHANNEL));

        ArgumentCaptor<AccountQuery> queryCaptor = ArgumentCaptor.forClass(AccountQuery.class);
        verify(accountRepository).findIdList(queryCaptor.capture());
        assertEquals(AccountEnum.Client.CHANNEL, queryCaptor.getValue().getClient());
    }

    @Test
    @DisplayName("手机号为空时不查询并返回空集合")
    void queryAccountIdsByPhone_skipsBlankPhone() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        AccountFacadeProvider provider = provider(accountRepository);

        List<Long> ids = provider.queryAccountIdsByPhone(AccountPhoneRpcQuery.of(" "));

        assertTrue(ids.isEmpty());
        verify(accountRepository, never()).findIdList(any());
    }

    @Test
    @DisplayName("批量查询账号按ID过滤并返回最近登录时间")
    void listAccountByIds_returnsLastLoginTime() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        AccountFacadeProvider provider = provider(accountRepository);
        LocalDateTime loginTime = LocalDateTime.of(2026, 11, 12, 15, 35, 29);
        AccountVO account = new AccountVO();
        account.setId(100L);
        account.setPhone("15000009981");
        account.setLastLoginTime(loginTime);
        when(accountRepository.accountList(any(AccountQuery.class))).thenReturn(List.of(account));

        List<AccountGroupVO> result = provider.listAccountByIds(
                AccountIdListRpcQuery.of(null, List.of(100L)));

        assertEquals(1, result.size());
        assertEquals("15000009981", result.getFirst().getPhone());
        assertEquals(loginTime, result.getFirst().getLastLoginTime());
        ArgumentCaptor<AccountQuery> queryCaptor = ArgumentCaptor.forClass(AccountQuery.class);
        verify(accountRepository).accountList(queryCaptor.capture());
        assertEquals(List.of(100L), queryCaptor.getValue().getIdList());
        assertNull(queryCaptor.getValue().getClient());
    }

    @Test
    @DisplayName("批量查询账号ID为空时不查库")
    void listAccountByIds_skipsEmptyIds() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        AccountFacadeProvider provider = provider(accountRepository);

        List<AccountGroupVO> result = provider.listAccountByIds(
                AccountIdListRpcQuery.of(AccountEnum.Client.CHANNEL, List.of()));

        assertTrue(result.isEmpty());
        verify(accountRepository, never()).accountList(any());
    }

    @Test
    @DisplayName("单账号查询返回最近登录时间")
    void accountInfo_returnsLastLoginTime() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        AccountFacadeProvider provider = provider(accountRepository);
        LocalDateTime loginTime = LocalDateTime.of(2026, 11, 12, 15, 35, 29);
        AccountVO account = new AccountVO();
        account.setId(100L);
        account.setPhone("15000009981");
        account.setLastLoginTime(loginTime);
        when(accountRepository.account(AccountEnum.Client.CHANNEL, 100L)).thenReturn(account);

        AccountGroupVO result = provider.accountInfo(
                AccountIdRpcQuery.of(AccountEnum.Client.CHANNEL, 100L));

        assertEquals(loginTime, result.getLastLoginTime());
    }

    private AccountFacadeProvider provider(AccountRepository accountRepository) {
        return new AccountFacadeProvider(accountRepository, mock(MemberRepository.class),
                mock(AccountDomain.class), mock(ChannelClientDomain.class), mock(UserClientDomain.class),
                mock(InviteTreeDomain.class));
    }
}
