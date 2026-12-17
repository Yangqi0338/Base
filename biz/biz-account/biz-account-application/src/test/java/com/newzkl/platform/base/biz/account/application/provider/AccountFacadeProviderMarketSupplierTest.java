package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicy;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicySupport;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.domain.service.InviteTreeDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.model.auth.req.IdentityCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.common.ddd.facade.IdentityRegisterRpcReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountFacadeProviderMarketSupplierTest {

    @Test
    void registerPassesMarketSupplierIdIndependentlyFromInviteAccount() {
        AccountDomain accountDomain = mock(AccountDomain.class);
        AccountFacadeProvider provider = new AccountFacadeProvider(mock(AccountRepository.class),
                mock(MemberRepository.class), accountDomain, mock(ChannelClientDomain.class), mock(UserClientDomain.class),
                mock(InviteTreeDomain.class));
        IdentityRegisterRpcReq rpcReq = new IdentityRegisterRpcReq();
        rpcReq.setIdentity(AccountEnum.Identity.CHANNEL);
        rpcReq.setMarketSupplierId(20L);
        rpcReq.setInviteAccountId(30L);
        AccountVO account = new AccountVO();
        account.setId(100L);
        when(accountDomain.register(rpcReq)).thenReturn(account);
        AbsIdentityPolicy policy = mock(AbsIdentityPolicy.class);

        try (MockedStatic<AbsIdentityPolicySupport> policies = mockStatic(AbsIdentityPolicySupport.class)) {
            policies.when(() -> AbsIdentityPolicySupport.getPolicy(AccountEnum.Identity.CHANNEL)).thenReturn(policy);
            provider.register(List.of(rpcReq));
        }

        ArgumentCaptor<IdentityCustomSaveReq> captor = ArgumentCaptor.forClass(IdentityCustomSaveReq.class);
        verify(policy).customRegister(captor.capture());
        assertEquals(20L, captor.getValue().getMarketSupplierId());
        assertEquals(30L, captor.getValue().getInviteAccountId());
    }
}
