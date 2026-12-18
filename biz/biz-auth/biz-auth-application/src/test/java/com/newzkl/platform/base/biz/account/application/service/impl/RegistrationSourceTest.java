package com.newzkl.platform.base.biz.account.application.service.impl;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.newzkl.platform.base.common.core.model.enums.EnumDeserializerModifier;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.biz.auth.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.auth.model.oauth.req.LoginReq;
import com.newzkl.platform.base.biz.auth.model.oauth.req.RegisterReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.auth.AuthEnum;
import com.newzkl.platform.base.biz.auth.model.oauth.res.LoginRes;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class RegistrationSourceTest {
    private final ObjectMapper mapper = new ObjectMapper().registerModule(
            new SimpleModule().setDeserializerModifier(new EnumDeserializerModifier()));
    private final AccountLoginServiceImpl service = mock(AccountLoginServiceImpl.class, CALLS_REAL_METHODS);
    private final AccountApi api = mock(AccountApi.class);

    @Test
    void loginFallbackCarriesStoreThroughRegistration() throws Exception {
        LoginReq login = mapper.readValue("{\"channelSource\":1,\"channelSourceId\":37}", LoginReq.class);
        RegisterReq req = ReflectionTestUtils.invokeMethod(service, "buildRegisterReq", login);
        register(req);
        verify(api).register(argThat(list -> list.getFirst().getChannelSource() == AuthEnum.ChannelSource.STORE
                && Long.valueOf(37).equals(list.getFirst().getChannelSourceId())));
    }

    @Test
    void directChannelRegistrationAlsoPassesStoreToNewMember() throws Exception {
        RegisterReq req = mapper.readValue("{\"channelSource\":1,\"channelSourceId\":37}", RegisterReq.class);
        req.setIdentity(AccountEnum.Identity.CHANNEL);
        req.setCreateMember(CommonEnum.YesOrNo.YES);
        register(req);
        verify(api).register(argThat(list -> list.size() == 2 && list.getLast().getIdentity() == AccountEnum.Identity.MEMBER
                && list.getLast().getChannelSource() == AuthEnum.ChannelSource.STORE && list.getLast().getChannelSourceId() == 37L));
    }

    @Test
    void missingSourceRemainsOptional() {
        register(new RegisterReq());
        verify(api).register(anyList());
    }

    @Test
    void invalidPairsFailBeforeAccountLookup() throws Exception {
        for (String json : new String[]{"{\"channelSource\":1}", "{\"channelSourceId\":37}",
                "{\"channelSource\":1,\"channelSourceId\":0}", "{\"channelSource\":1,\"channelSourceId\":-1}"}) {
            RegisterReq req = mapper.readValue(json, RegisterReq.class);
            assertThrows(BusinessException.class, () -> register(req));
        }
        verifyNoInteractions(api);
    }

    @Test
    void unknownSourceIsNotTreatedAsMissing() {
        assertThrows(JsonMappingException.class, () -> mapper.readValue("{\"channelSource\":99}", RegisterReq.class));
    }

    @Test
    void existingAccountLoginDoesNotRegisterOrBind() throws Exception {
        LoginReq login = mapper.readValue("{\"channelSource\":1,\"channelSourceId\":37}", LoginReq.class);
        try (var security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getRequestClient).thenReturn(AccountEnum.Client.USER);
            LoginRes result = new LoginRes();
            doReturn(result).when(service).accountLogin(AccountEnum.Client.USER, login);
            assertEquals(result, service.loginRegister(AccountEnum.Client.USER, login));
            verify(service, never()).register(any(), any());
        }
    }

    private void register(RegisterReq req) {
        ReflectionTestUtils.setField(service, "accountApi", api);
        when(api.register(anyList())).thenReturn(new AccountRpcVO());
        req.setUsername("member");
        req.setType(AuthEnum.Type.WX_MINIAPP);
        req.setLogin(false);
        service.register(req.getIdentity() == AccountEnum.Identity.CHANNEL ? AccountEnum.Client.CHANNEL : AccountEnum.Client.USER, req);
    }
}
