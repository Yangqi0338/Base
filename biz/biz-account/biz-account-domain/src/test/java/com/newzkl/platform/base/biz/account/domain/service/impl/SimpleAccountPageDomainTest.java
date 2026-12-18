package com.newzkl.platform.base.biz.account.domain.service.impl;

import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.model.assembler.AccountAssemblerImpl;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.req.SimpleAccountQuery;
import com.newzkl.platform.base.biz.account.model.res.SimpleAccountRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 简易账号分页数据范围测试
 */
@ExtendWith(MockitoExtension.class)
class SimpleAccountPageDomainTest {

    @Mock
    private AccountRepository accountRepository;

    private AccountDomainImpl accountDomain;

    @BeforeEach
    void setUp() {
        accountDomain = new AccountDomainImpl(accountRepository, new AccountAssemblerImpl(), null, null, null);
    }

    @ParameterizedTest
    @EnumSource(value = AccountEnum.Client.class, names = {"ADMIN", "MMT_CHANNEL"})
    void privilegedClientsRequireIdentityAndUseRequestedFilters(AccountEnum.Client client) {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(client);

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> accountDomain.simpleAccountPage(new SimpleAccountQuery()));
            assertEquals(BaseErrorCode.PARAM.getCode(), exception.getCode());
            verifyNoInteractions(accountRepository);

            SimpleAccountQuery query = new SimpleAccountQuery();
            query.setIdentity(AccountEnum.Identity.CHANNEL);
            query.setNickname("渠道");
            accountDomain.simpleAccountPage(query);

            AccountQuery actual = captureAccountQuery();
            assertEquals(List.of(AccountEnum.Identity.CHANNEL), actual.getIdentityList());
            assertEquals("渠道", actual.getNickname());
            assertNull(actual.getClient());
        }
    }

    @ParameterizedTest
    @EnumSource(value = AccountEnum.Client.class, names = {"CHANNEL", "SUPPLIER", "PARTNER", "USER"})
    void otherClientsOnlyQueryOwnAccountAndClient(AccountEnum.Client client) {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(client);
            security.when(SecurityUtils::getAccountId).thenReturn(1001L);
            SimpleAccountQuery query = new SimpleAccountQuery();
            query.setIdList(List.of(9999L));
            query.setIdentity(AccountEnum.Identity.SUPPLIER);
            query.setNickname("目标");

            accountDomain.simpleAccountPage(query);

            AccountQuery actual = captureAccountQuery();
            assertEquals(List.of(1001L), actual.getIdList());
            assertEquals(client, actual.getClient());
            assertEquals("目标", actual.getNickname());
        }
    }

    @Test
    void otherClientRejectsMissingAccountId() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.CHANNEL);
            security.when(SecurityUtils::getAccountId).thenReturn(null);

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> accountDomain.simpleAccountPage(new SimpleAccountQuery()));

            assertEquals(BaseErrorCode.USER_NOT_LOGIN.getCode(), exception.getCode());
            verifyNoInteractions(accountRepository);
        }
    }

    @Test
    void rejectsMissingClient() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            BusinessException noClient = new BusinessException(AccountErrorCode.NO_CLIENT);
            security.when(SecurityUtils::getClient).thenThrow(noClient);

            BusinessException exception = assertThrows(BusinessException.class,
                    () -> accountDomain.simpleAccountPage(new SimpleAccountQuery()));

            assertEquals(AccountErrorCode.NO_CLIENT.getCode(), exception.getCode());
            verifyNoInteractions(accountRepository);
        }
    }

    private AccountQuery captureAccountQuery() {
        ArgumentCaptor<AccountQuery> captor = ArgumentCaptor.forClass(AccountQuery.class);
        verify(accountRepository).pageObj(captor.capture(), eq(SimpleAccountRes.class));
        return captor.getValue();
    }
}
