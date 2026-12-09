package com.newzkl.platform.base.biz.tenant.domain.context;

import java.util.function.Supplier;

/**
 * 租户上下文
 *
 * <p>普通查询使用当前线程租户；指定租户查询使用 {@link #callWithTenant(Long, Supplier)}，
 * 忽略租户查询使用 {@link #callIgnore(Supplier)}。MyBatis-Plus 租户插件使用本上下文
 * 决定当前 SQL 的租户条件。</p>
 *
 * @author KC
 */
public final class TenantContext {

        private static final ThreadLocal<Long> TENANT = new ThreadLocal<>();

    private static final ThreadLocal<Boolean> IGNORE = new ThreadLocal<>();

    private TenantContext() {
    }

    /**
     * 设置当前线程的目标租户
     *
     * @param tenantId 租户 ID
     */
    public static void set(Long tenantId) {
        TENANT.set(tenantId);
    }

    /**
     * 获取当前线程的目标租户
     *
     * @return 租户 ID，未设置返回 null
     */
    public static Long get() {
        return TENANT.get();
    }

    /**
     * 忽略租户隔离（仅平台级租户管理使用）
     *
     * @param ignore true=忽略
     */
    public static void setIgnore(boolean ignore) {
        if (ignore) {
            IGNORE.set(Boolean.TRUE);
        } else {
            IGNORE.remove();
        }
    }

    /**
     * 当前线程是否忽略租户隔离
     *
     * @return true=忽略
     */
    public static boolean isIgnore() {
        return Boolean.TRUE.equals(IGNORE.get());
    }

    /**
     * 在指定租户下执行有返回值业务
     *
     * <p>执行结束后恢复调用前的租户和忽略标记，支持嵌套调用。</p>
     *
     * @param tenantId 目标租户
     * @param action   业务动作
     * @param <T>      返回值类型
     * @return 业务结果
     */
    public static <T> T callWithTenant(Long tenantId, Supplier<T> action) {
        Long previousTenant = TENANT.get();
        boolean previousIgnore = isIgnore();
        TENANT.set(tenantId);
        IGNORE.remove();
        try {
            return action.get();
        } finally {
            restore(previousTenant, previousIgnore);
        }
    }

    /**
     * 在指定租户下执行无返回值业务
     *
     * @param tenantId 目标租户
     * @param action   业务动作
     */
    public static void runWithTenant(Long tenantId, Runnable action) {
        callWithTenant(tenantId, () -> {
            action.run();
            return null;
        });
    }

    /**
     * 在忽略租户隔离的上下文中执行有返回值业务
     *
     * <p>执行结束后恢复调用前的租户和忽略标记，支持嵌套调用。</p>
     *
     * @param action 业务动作
     * @param <T>    返回值类型
     * @return 业务结果
     */
    public static <T> T callIgnore(Supplier<T> action) {
        Long previousTenant = TENANT.get();
        boolean previousIgnore = isIgnore();
        IGNORE.set(Boolean.TRUE);
        try {
            return action.get();
        } finally {
            restore(previousTenant, previousIgnore);
        }
    }

    /**
     * 在忽略租户隔离的上下文中执行无返回值业务
     *
     * @param action 业务动作
     */
    public static void runIgnore(Runnable action) {
        callIgnore(() -> {
            action.run();
            return null;
        });
    }

    /**
     * 清理当前线程的租户上下文
     */
    public static void clear() {
        TENANT.remove();
        IGNORE.remove();
    }

    private static void restore(Long tenantId, boolean ignore) {
        if (tenantId == null) {
            TENANT.remove();
        } else {
            TENANT.set(tenantId);
        }
        if (ignore) {
            IGNORE.set(Boolean.TRUE);
        } else {
            IGNORE.remove();
        }
    }
}
