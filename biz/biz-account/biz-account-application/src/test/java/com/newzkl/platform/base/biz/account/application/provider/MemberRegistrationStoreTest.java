package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.application.service.policy.identity.MemberIdentityPolicy;
import com.newzkl.platform.base.biz.account.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreAccountApi;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicySupport;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.common.ddd.facade.IdentityRegisterRpcReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.auth.AuthEnum;
import org.junit.jupiter.api.Test;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class MemberRegistrationStoreTest {
    private final StoreAccountApi stores = mock(StoreAccountApi.class);
    private final ChannelApi channels = mock(ChannelApi.class);
    private final AccountDomain accounts = mock(AccountDomain.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final TransactionStatus status = mock(TransactionStatus.class);
    private final AccountFacadeProvider provider = new AccountFacadeProvider(null, null, accounts, null, null);

    @Test
    void explicitStoreTakesPriorityOverInviter() {
        IdentityRegisterRpcReq req = memberRequest();
        req.setInviteAccountId(22L);
        req.setInviteIdentityList(AccountEnum.Identity.CHANNEL.getCode().toString());
        register(req);
        verify(stores).bindOnRegistration(argThat(it -> it.getAccountId() == 11L && it.getStoreId() == 33L
                && it.getIsDefault() == null));
        verifyNoMoreInteractions(stores, channels);
    }

    @Test
    void absentSourceAndInviterDoNotBind() {
        IdentityRegisterRpcReq req = memberRequest();
        req.setChannelSource(null);
        req.setChannelSourceId(null);
        register(req);
        verifyNoInteractions(stores, channels);
    }

    @Test
    void bindingErrorEscapesRegistrationTransaction() {
        doThrow(new IllegalStateException()).when(stores).bindOnRegistration(any());
        assertThrows(IllegalStateException.class, () -> register(memberRequest()));
        verify(transactions).rollback(status);
        verify(transactions, never()).commit(any());
    }

    private IdentityRegisterRpcReq memberRequest() {
        IdentityRegisterRpcReq req = new IdentityRegisterRpcReq();
        req.setIdentity(AccountEnum.Identity.MEMBER);
        req.setChannelSource(AuthEnum.ChannelSource.STORE);
        req.setChannelSourceId(33L);
        return req;
    }

    private void register(IdentityRegisterRpcReq req) {
        AccountVO account = new AccountVO();
        account.setId(11L);
        when(accounts.register(req)).thenReturn(account);
        MemberIdentityPolicy policy = spy(new MemberIdentityPolicy(mock(MemberRepository.class), stores, channels));
        ReflectionTestUtils.setField(policy, "userDomain", mock(UserClientDomain.class));
        doNothing().when(policy).autoBindDefaultSuperAdmin(anyLong());
        try (var policies = mockStatic(AbsIdentityPolicySupport.class)) {
            policies.when(() -> AbsIdentityPolicySupport.getPolicy(AccountEnum.Identity.MEMBER)).thenReturn(policy);
            when(transactions.getTransaction(any())).thenReturn(status);
            ProxyFactory proxy = new ProxyFactory(provider);
            TransactionInterceptor interceptor = new TransactionInterceptor();
            interceptor.setTransactionManager(transactions);
            interceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
            proxy.addAdvice(interceptor);
            ((AccountFacade) proxy.getProxy()).register(List.of(req));
        }
    }
}
