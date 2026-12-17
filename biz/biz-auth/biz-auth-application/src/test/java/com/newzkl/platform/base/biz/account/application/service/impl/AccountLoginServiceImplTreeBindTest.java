package com.newzkl.platform.base.biz.account.application.service.impl;

import com.newzkl.platform.base.biz.auth.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.auth.model.oauth.req.RegisterReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.redis.utils.SmsMethod;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code AccountLoginServiceImpl.doRegister} 邀请树挂链织入测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器。邀请码注册成功后经 port 织入树绑定,
 * 无邀请码注册不触树; 覆盖 doRegister 真链路(SMS 静态桩)</p>
 *
 * @author noah
 */
@DisplayName("注册织入邀请树绑定")
class AccountLoginServiceImplTreeBindTest {

    private static final Long EXIST_ID = 100L;
    private static final Long INVITER_ID = 200L;
    private static final Long REGISTERED_ID = 300L;

    private final AccountApi accountApi = mock(AccountApi.class);

    private final AccountLoginServiceImpl service = new AccountLoginServiceImpl(
            null, null, accountApi, null, null, null);

    /**
     * 构造注册请求
     *
     * @param yqm 邀请码, 可空
     * @return 注册请求
     */
    private RegisterReq req(String yqm) {
        RegisterReq req = new RegisterReq();
        req.setPhone("13800138000");
        req.setCode("1234");
        req.setYqm(yqm);
        return req;
    }

    /**
     * 构造已存在的同凭证账号(注销未回收态, 避开存量反相守卫: ENABLE 抛「账号已存在」/DISABLE 抛封禁)
     *
     * @return 账号VO
     */
    private AccountRpcVO existAccount() {
        AccountRpcVO vo = new AccountRpcVO();
        vo.setId(EXIST_ID);
        vo.setClient(AccountEnum.Client.USER);
        vo.setState(AccountEnum.State.DESTROY);
        return vo;
    }

    @Test
    @DisplayName("邀请码注册成功后按 注册账号id+邀请人id 织入树绑定")
    void shouldBindInviteTreeAfterYqmRegister() {
        when(accountApi.accountList(null, "13800138000")).thenReturn(List.of(existAccount()));
        AccountRpcVO inviter = new AccountRpcVO();
        inviter.setId(INVITER_ID);
        inviter.setClient(AccountEnum.Client.CHANNEL);
        when(accountApi.account("INV")).thenReturn(inviter);
        AccountRpcVO registered = new AccountRpcVO();
        registered.setId(REGISTERED_ID);
        registered.setClient(AccountEnum.Client.USER);
        when(accountApi.register(anyList())).thenReturn(registered);

        try (MockedStatic<SmsMethod> sms = mockStatic(SmsMethod.class)) {
            sms.when(() -> SmsMethod.verificationCode(any())).thenReturn(true);

            ReflectionTestUtils.invokeMethod(service, "doRegister", AccountEnum.Client.USER, req("INV"));
        }

        verify(accountApi).bindInvite(REGISTERED_ID, INVITER_ID);
    }

    @Test
    @DisplayName("无邀请码注册不触树绑定")
    void shouldSkipBindWithoutYqm() {
        when(accountApi.accountList(null, "13800138000")).thenReturn(List.of(existAccount()));
        AccountRpcVO registered = new AccountRpcVO();
        registered.setId(REGISTERED_ID);
        registered.setClient(AccountEnum.Client.USER);
        when(accountApi.register(anyList())).thenReturn(registered);

        try (MockedStatic<SmsMethod> sms = mockStatic(SmsMethod.class)) {
            sms.when(() -> SmsMethod.verificationCode(any())).thenReturn(true);

            ReflectionTestUtils.invokeMethod(service, "doRegister", AccountEnum.Client.USER, req(null));
        }

        verify(accountApi, never()).bindInvite(any(), any());
    }
}
