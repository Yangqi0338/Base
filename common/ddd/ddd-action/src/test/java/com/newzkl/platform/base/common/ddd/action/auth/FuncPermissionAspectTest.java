package com.newzkl.platform.base.common.ddd.action.auth;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@code FuncPermissionAspect} 单测
 *
 * <p>覆盖开关解析(显式配置优先于 profile 兜底)、权限码匹配(通配/精确/空清单),
 * 以及切面在「关闭」与「方法无注解」两条路径上的直通行为。
 * 涉及 sa-token 会话(放行/拒绝)的用例需静态 {@code StpUtil}, 不在此层覆盖。</p>
 *
 * @author KC
 */
class FuncPermissionAspectTest {

    /**
     * 构造切面并注入给定环境
     *
     * <p>切面用字段注入 {@code Environment}, 无公开 setter, 测试侧以反射注入避免为测试改生产代码。</p>
     *
     * @param environment 运行环境
     * @return 切面实例
     */
    private static FuncPermissionAspect aspectOf(MockEnvironment environment) {
        FuncPermissionAspect aspect = new FuncPermissionAspect();
        try {
            java.lang.reflect.Field field = FuncPermissionAspect.class.getDeclaredField("environment");
            field.setAccessible(true);
            field.set(aspect, environment);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("注入 Environment 失败", e);
        }
        return aspect;
    }

    /**
     * 显式开启: 配置 true 即启用, 与 profile 无关
     */
    @Test
    void isEnabledWhenPropertyTrueInAnyProfile() {
        MockEnvironment env = new MockEnvironment().withProperty("platform.security.func-permission-enabled", "true");
        assertTrue(aspectOf(env).isEnabled());
    }

    /**
     * 显式关闭: 配置 false 即停用, 生产 profile 也停用
     */
    @Test
    void isDisabledWhenPropertyFalseEvenInProd() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("platform.security.func-permission-enabled", "false");
        env.setActiveProfiles("prod");
        assertFalse(aspectOf(env).isEnabled());
    }

    /**
     * 未配置 + 生产 profile: 兜底启用
     */
    @Test
    void isEnabledByDefaultInProdProfile() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        assertTrue(aspectOf(env).isEnabled());
    }

    /**
     * 未配置 + 非生产 profile: 兜底停用, 避免联调期误伤
     */
    @Test
    void isDisabledByDefaultInDevProfile() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("dev");
        assertFalse(aspectOf(env).isEnabled());
    }

    /**
     * 权限匹配: 空清单/无命中为 false, 精确命中与通配 {@code *} 为 true
     */
    @Test
    void hasPermissionMatchesExactCodeAndWildcard() {
        assertFalse(FuncPermissionAspect.hasPermission(null, "store.StoreGoodsController#updateAgg"));
        assertFalse(FuncPermissionAspect.hasPermission(List.of(), "store.StoreGoodsController#updateAgg"));
        assertFalse(FuncPermissionAspect.hasPermission(List.of("store.StoreController#edit"), "store.StoreGoodsController#updateAgg"));
        assertTrue(FuncPermissionAspect.hasPermission(List.of("store.StoreGoodsController#updateAgg"), "store.StoreGoodsController#updateAgg"));
        assertTrue(FuncPermissionAspect.hasPermission(List.of("*"), "store.StoreGoodsController#updateAgg"));
    }

    /**
     * 开关关闭时: 直接放行, 不解析注解也不取会话权限
     *
     * @throws Throwable 目标方法异常
     */
    @Test
    void proceedsDirectlyWhenDisabled() throws Throwable {
        MockEnvironment env = new MockEnvironment()
                .withProperty("platform.security.func-permission-enabled", "false");
        FuncPermissionAspect aspect = aspectOf(env);

        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        when(pjp.proceed()).thenReturn("ok");

        assertEquals("ok", aspect.check(pjp));
    }

    /**
     * 开关开启但目标方法无 {@code @FuncPermission}: 无功能码, 直接放行
     *
     * @throws Throwable 目标方法异常
     */
    @Test
    void proceedsWhenNoFuncPermissionAnnotation() throws Throwable {
        MockEnvironment env = new MockEnvironment()
                .withProperty("platform.security.func-permission-enabled", "true");
        FuncPermissionAspect aspect = aspectOf(env);

        NoAnnotationTarget target = new NoAnnotationTarget();
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(pjp.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(NoAnnotationTarget.class.getMethod("read"));
        when(pjp.getTarget()).thenReturn(target);
        when(pjp.proceed()).thenReturn("ok");

        assertEquals("ok", aspect.check(pjp));
    }

    /**
     * 无注解目标, 供直通用例使用
     */
    static class NoAnnotationTarget {

        /**
         * 无权限注解的方法
         *
         * @return 固定值
         */
        public String read() {
            return "ok";
        }
    }
}
