package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.domain.service.InviteTreeDomain;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.model.req.ChannelReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.facade.ChannelRegisterReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 渠道身份注册回填
 */
class AccountFacadeProviderRegisterChannelTest {

    @Test
    void channelIdentityWritesOpenStateAndStoreFields() {
        ChannelClientDomain channelDomain = mock(ChannelClientDomain.class);
        AccountFacadeProvider provider = provider(channelDomain);
        when(channelDomain.channelEdit(any())).thenReturn(true);
        ChannelRegisterReq req = new ChannelRegisterReq();
        req.setAccountId(100L);
        req.setIdentity(AccountEnum.Identity.CHANNEL);
        req.setStorePermission(CommonEnum.YesOrNo.YES);
        req.setContactName("张三");
        req.setStoreName("门店A");
        req.setContactPhone("13800000000");

        assertTrue(provider.registerChannel(req));

        ArgumentCaptor<ChannelReq> captor = ArgumentCaptor.forClass(ChannelReq.class);
        verify(channelDomain).channelEdit(captor.capture());
        ChannelReq channelReq = captor.getValue();
        assertEquals(100L, channelReq.getId());
        assertEquals(ChannelEnum.State.OPEN, channelReq.getState());
        assertEquals(CommonEnum.YesOrNo.YES, channelReq.getStorePermission());
        assertEquals("张三", channelReq.getContactsName());
        assertEquals("门店A", channelReq.getStoreName());
        assertEquals("13800000000", channelReq.getContactsWay());
    }

    @Test
    void memberIdentityDoesNotBackfillChannel() {
        ChannelClientDomain channelDomain = mock(ChannelClientDomain.class);
        AccountFacadeProvider provider = provider(channelDomain);
        ChannelRegisterReq req = new ChannelRegisterReq();
        req.setAccountId(200L);
        req.setIdentity(AccountEnum.Identity.MEMBER);
        req.setContactName("李四");
        req.setStoreName("门店B");
        req.setContactPhone("13900000000");

        assertFalse(provider.registerChannel(req));

        verifyNoInteractions(channelDomain);
    }

    private AccountFacadeProvider provider(ChannelClientDomain channelDomain) {
        return new AccountFacadeProvider(mock(AccountRepository.class), mock(MemberRepository.class),
                mock(AccountDomain.class), channelDomain, mock(UserClientDomain.class), mock(InviteTreeDomain.class));
    }
}
