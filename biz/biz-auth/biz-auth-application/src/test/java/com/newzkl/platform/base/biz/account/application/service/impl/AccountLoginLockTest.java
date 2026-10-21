package com.newzkl.platform.base.biz.account.application.service.impl;

import com.newzkl.platform.base.biz.auth.model.oauth.req.CodeUpdateUsernameReq;
import com.newzkl.platform.base.biz.auth.model.oauth.req.LoginReq;
import com.newzkl.platform.base.biz.auth.model.oauth.req.RegisterReq;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 登录/注册写入口分布式锁声明测试
 *
 * <p>注册与改绑手机号必须按手机号维度加锁, 且锁切面位于事务外层(见 DistributedLockAspectOrderTest),
 * 保证"先查后写"判重与事务提交原子, 防并发双写。
 *
 * @author KC
 */
@DisplayName("注册/改绑手机号分布式锁")
class AccountLoginLockTest {

    @Test
    @DisplayName("注册、登录即注册、改绑手机号均按手机号加锁")
    void accountWriteEntryShouldDeclarePhoneLock() throws NoSuchMethodException {
        assertPhoneLocked(AccountLoginServiceImpl.class.getMethod(
                "register", AccountEnum.Client.class, RegisterReq.class));
        assertPhoneLocked(AccountLoginServiceImpl.class.getMethod(
                "loginRegister", AccountEnum.Client.class, LoginReq.class));
        assertPhoneLocked(AccountLoginServiceImpl.class.getMethod(
                "editUsername", CodeUpdateUsernameReq.class));
    }

    /**
     * 断言方法声明了手机号维度的分布式锁
     *
     * @param method 目标方法
     */
    private void assertPhoneLocked(Method method) {
        DistributedLock lock = method.getAnnotation(DistributedLock.class);
        assertNotNull(lock, method.getName() + " 必须声明 @DistributedLock");
        assertTrue(lock.key().startsWith("'account:phone:'"),
                method.getName() + " 锁 key 必须以 account:phone: 开头, 实际: " + lock.key());
    }
}
