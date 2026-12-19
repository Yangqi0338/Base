package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("单账户查询账号类型兜底")
class AccountPurseDomainImplSingleAccountScopeTest {

    @Mock
    private AccountPurseRepository accountPurseRepository;
    @Mock
    private AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

    @Test
    @DisplayName("MMT_CHANNEL 指定账号且未传 accountType: 不补登录身份默认类型")
    void mmtSpecifiedAccountKeepsAccountTypeNull() {
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(List.of());
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(200L);
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClientOrNull).thenReturn(AccountEnum.Client.MMT_CHANNEL);
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.MMT_CHANNEL);

            domain().queryAccountPurse(query);
        }
        ArgumentCaptor<AccountPurseQuery> captor = ArgumentCaptor.forClass(AccountPurseQuery.class);
        verify(accountPurseRepository).queryAccountPurse(captor.capture());
        assertNull(captor.getValue().getAccountType());
    }

    @Test
    @DisplayName("ADMIN 指定账号且未传 accountType: 不按登录身份补类型")
    void adminSpecifiedAccountKeepsAccountTypeNull() {
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(List.of());
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(200L);
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClientOrNull).thenReturn(AccountEnum.Client.ADMIN);

            domain().queryAccountPurse(query);
            security.verify(SecurityUtils::getIdentity, never());
        }
        ArgumentCaptor<AccountPurseQuery> captor = ArgumentCaptor.forClass(AccountPurseQuery.class);
        verify(accountPurseRepository).queryAccountPurse(captor.capture());
        assertNull(captor.getValue().getAccountType());
    }

    @Test
    @DisplayName("普通会员指定账号且未传 accountType: 仍按登录身份兜底")
    void memberSpecifiedAccountUsesIdentity() {
        when(accountPurseRepository.queryAccountPurse(any(AccountPurseQuery.class))).thenReturn(List.of());
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(200L);
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClientOrNull).thenReturn(AccountEnum.Client.USER);
            security.when(SecurityUtils::getIdentity).thenReturn(AccountEnum.Identity.MEMBER);

            domain().queryAccountPurse(query);
        }
        ArgumentCaptor<AccountPurseQuery> captor = ArgumentCaptor.forClass(AccountPurseQuery.class);
        verify(accountPurseRepository).queryAccountPurse(captor.capture());
        assertEquals(PurseEnum.User.MEMBER, captor.getValue().getAccountType());
    }

    private AccountPurseDomainImpl domain() {
        return new AccountPurseDomainImpl(accountPurseRepository, accountPurseAlterRecordAssembler, null, null);
    }
}
