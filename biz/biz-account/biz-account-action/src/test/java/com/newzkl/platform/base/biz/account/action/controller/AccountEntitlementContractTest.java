package com.newzkl.platform.base.biz.account.action.controller;

import com.newzkl.platform.base.biz.account.action.task.AccountEntitlementExpireTask;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 账号权益接口与过期任务契约测试
 *
 * @author KC
 */
@DisplayName("账号权益接口契约")
class AccountEntitlementContractTest {

    @Test
    @DisplayName("当前权益接口路径与请求方式")
    void shouldExposeCurrentPath() throws NoSuchMethodException {
        RequestMapping mapping = AccountEntitlementController.class.getAnnotation(RequestMapping.class);
        assertNotNull(mapping);
        assertArrayEquals(new String[]{"/account/entitlement"}, mapping.value());

        Method current = AccountEntitlementController.class.getMethod("current", PrivilegeEnum.PlanType.class);
        assertArrayEquals(new String[]{"/current"}, current.getAnnotation(GetMapping.class).value());
    }

    @Test
    @DisplayName("仅业务端账号可查询自己的权益")
    void shouldLimitToBusinessClients() {
        RoleLimit limit = AccountEntitlementController.class.getAnnotation(RoleLimit.class);
        assertNotNull(limit, "AccountEntitlementController 必须声明 @RoleLimit");
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.SUPPLIER, AccountEnum.Client.CHANNEL,
                AccountEnum.Client.MMT_CHANNEL}, limit.client());
    }

    @Test
    @DisplayName("过期任务注册 XxlJob 并加分布式锁")
    void shouldRegisterExpireTaskWithLock() throws NoSuchMethodException {
        Method expire = AccountEntitlementExpireTask.class.getMethod("expire");
        XxlJob job = expire.getAnnotation(XxlJob.class);
        assertNotNull(job, "过期任务缺少 @XxlJob");
        assertEquals("accountEntitlementExpire", job.value());
        DistributedLock lock = expire.getAnnotation(DistributedLock.class);
        assertNotNull(lock, "过期任务缺少 @DistributedLock");
        assertEquals("'accountEntitlementExpire'", lock.key());
    }
}
