package com.newzkl.platform.base.common.core.redis.utils;

import com.newzkl.platform.base.common.core.model.enums.SmsEnum;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.model.req.VerificationCodeReq;
import com.newzkl.platform.base.common.core.sms.CodeReq;
import com.newzkl.platform.base.common.core.sms.SmsConfig;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

/**
 * 短信验证码 TTL / 一次性消费 / 手机号+IP 限流 单元测试
 *
 * <p>纯 JUnit 5 + Mockito 静态 mock, 不连 Redis、不发短信。
 *
 * @author KC
 */
@DisplayName("短信验证码 TTL/一次性/限流")
class SmsMethodTest {

    private static final String PHONE = "13800138000";
    private static final String IP = "203.0.113.7";

    private MockedStatic<RedisUtil> redisMock;

    private MockedStatic<SecurityContextHolder> securityMock;

    @AfterEach
    void tearDown() {
        if (redisMock != null) {
            redisMock.close();
        }
        if (securityMock != null) {
            securityMock.close();
        }
    }

    @Test
    @DisplayName("验证码 key 为 SMS_CODE + 类型 + 手机号, 不再写 legacy Hash")
    void codeKeyShouldBeStringKeyWithTypeAndPhone() {
        String key = SmsMethod.codeKey(SmsEnum.Type.Login, PHONE);

        assertEquals(RedisEnum.Key.SMS_CODE.getCode(SmsEnum.Type.Login, PHONE), key);
        assertTrue(key.contains(SmsEnum.Type.Login.name()));
        assertTrue(key.contains(PHONE));
    }

    @Test
    @DisplayName("校验通过后删除验证码 (一次性, 防重放)")
    void verificationCodeShouldConsumeCodeOnSuccess() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(SmsMethod.codeKey(SmsEnum.Type.Login, PHONE))).thenReturn("123456");

        VerificationCodeReq req = new VerificationCodeReq();
        req.setPhone(PHONE);
        req.setType(SmsEnum.Type.Login);
        req.setCode("123456");

        assertTrue(SmsMethod.verificationCode(req));
        redisMock.verify(() -> RedisUtil.del(SmsMethod.codeKey(SmsEnum.Type.Login, PHONE)));
    }

    @Test
    @DisplayName("验证码不匹配时不删除, 留待用户重试")
    void verificationCodeShouldKeepCodeOnMismatch() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(SmsMethod.codeKey(SmsEnum.Type.Login, PHONE))).thenReturn("654321");

        VerificationCodeReq req = new VerificationCodeReq();
        req.setPhone(PHONE);
        req.setType(SmsEnum.Type.Login);
        req.setCode("123456");

        assertFalse(SmsMethod.verificationCode(req));
        redisMock.verify(() -> RedisUtil.del(anyString()), never());
    }

    @Test
    @DisplayName("验证码过期/不存在时校验失败")
    void verificationCodeShouldFailWhenCodeExpired() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(SmsMethod.codeKey(SmsEnum.Type.Register, PHONE))).thenReturn(null);

        VerificationCodeReq req = new VerificationCodeReq();
        req.setPhone(PHONE);
        req.setType(SmsEnum.Type.Register);
        req.setCode("123456");

        assertFalse(SmsMethod.verificationCode(req));
        redisMock.verify(() -> RedisUtil.del(anyString()), never());
    }

    @Test
    @DisplayName("发送验证码写入 String key 并带 TTL")
    void sendNotifyCodeShouldStoreCodeWithTtl() {
        redisMock = mockStatic(RedisUtil.class);
        securityMock = mockStatic(SecurityContextHolder.class);
        securityMock.when(SecurityContextHolder::isProd).thenReturn(false);
        long ttl = SmsConfig.codeExpireSeconds;

        try (MockedStatic<com.newzkl.platform.base.common.core.sms.SmsMethod> smsMock =
                     Mockito.mockStatic(com.newzkl.platform.base.common.core.sms.SmsMethod.class)) {
            smsMock.when(() -> com.newzkl.platform.base.common.core.sms.SmsMethod.sendCode(any(CodeReq.class)))
                    .thenReturn(true);

            CodeReq codeReq = new CodeReq();
            codeReq.setPhone(PHONE);
            codeReq.setType(SmsEnum.Type.Login);
            codeReq.setIp(IP);

            PlatformResult<Object> result = SmsMethod.sendNotifyCode(codeReq);

            assertTrue(result.isSuccess());
            redisMock.verify(() -> RedisUtil.set(
                    eq(SmsMethod.codeKey(SmsEnum.Type.Login, PHONE)), anyString(), eq(ttl)));
        }
    }

    @Test
    @DisplayName("生产环境 IP 分钟限流命中时拒绝发送")
    void checkSendCountShouldRejectWhenIpMinuteLimitExceeded() {
        redisMock = mockStatic(RedisUtil.class);
        securityMock = mockStatic(SecurityContextHolder.class);
        securityMock.when(SecurityContextHolder::isProd).thenReturn(true);
        redisMock.when(() -> RedisUtil.<Integer>hGet(anyString(), any())).thenReturn(0);
        redisMock.when(() -> RedisUtil.numGet(SmsMethod.ipMinuteKey(IP)))
                .thenReturn((long) SmsConfig.ipMinuteLimit);

        PlatformResult<Integer[]> result = SmsMethod.checkSendCount(PHONE, IP);

        assertFalse(result.isSuccess());
        assertEquals("发送过于频繁，请稍后再试", result.getMessage());
    }

    @Test
    @DisplayName("生产环境 IP 小时限流命中时拒绝发送")
    void checkSendCountShouldRejectWhenIpHourLimitExceeded() {
        redisMock = mockStatic(RedisUtil.class);
        securityMock = mockStatic(SecurityContextHolder.class);
        securityMock.when(SecurityContextHolder::isProd).thenReturn(true);
        redisMock.when(() -> RedisUtil.<Integer>hGet(anyString(), any())).thenReturn(0);
        redisMock.when(() -> RedisUtil.numGet(SmsMethod.ipMinuteKey(IP))).thenReturn(0L);
        redisMock.when(() -> RedisUtil.numGet(SmsMethod.ipHourKey(IP)))
                .thenReturn((long) SmsConfig.ipHourLimit);

        PlatformResult<Integer[]> result = SmsMethod.checkSendCount(PHONE, IP);

        assertFalse(result.isSuccess());
        assertEquals("发送次数已达上限，请稍后再试", result.getMessage());
    }

    @Test
    @DisplayName("生产环境发送成功后累计 IP 计数, 首次写入设置窗口 TTL")
    void alterSendCountShouldIncrementIpCountersInProd() {
        redisMock = mockStatic(RedisUtil.class);
        securityMock = mockStatic(SecurityContextHolder.class);
        securityMock.when(SecurityContextHolder::isProd).thenReturn(true);
        redisMock.when(() -> RedisUtil.incrBy(SmsMethod.ipMinuteKey(IP))).thenReturn(1L);
        redisMock.when(() -> RedisUtil.incrBy(SmsMethod.ipHourKey(IP))).thenReturn(1L);

        SmsMethod.alterSendCount(PHONE, new Integer[]{0, 0}, IP);

        redisMock.verify(() -> RedisUtil.expire(SmsMethod.ipMinuteKey(IP), 60L));
        redisMock.verify(() -> RedisUtil.expire(SmsMethod.ipHourKey(IP), 3600L));
        redisMock.verify(() -> RedisUtil.hSet(anyString(), eq(PHONE), any()), times(2));
    }

    @Test
    @DisplayName("非生产环境不累计 IP 计数 (与既有手机号限流口径一致)")
    void alterSendCountShouldSkipIpCountersOutsideProd() {
        redisMock = mockStatic(RedisUtil.class);
        securityMock = mockStatic(SecurityContextHolder.class);
        securityMock.when(SecurityContextHolder::isProd).thenReturn(false);

        SmsMethod.alterSendCount(PHONE, new Integer[]{0, 0}, IP);

        redisMock.verify(() -> RedisUtil.incrBy(anyString()), never());
    }
}
