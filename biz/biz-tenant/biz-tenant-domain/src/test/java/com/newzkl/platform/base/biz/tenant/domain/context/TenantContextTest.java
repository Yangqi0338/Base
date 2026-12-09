package com.newzkl.platform.base.biz.tenant.domain.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 租户上下文测试
 *
 * @author KC
 */
class TenantContextTest {

    @AfterEach
    void clear() {
        TenantContext.clear();
    }

    @Test
    void callWithTenantRestoresPreviousContext() {
        TenantContext.set(1L);
        TenantContext.setIgnore(true);

        Long result = TenantContext.callWithTenant(2L, () -> {
            assertEquals(2L, TenantContext.get());
            assertFalse(TenantContext.isIgnore());
            return 3L;
        });

        assertEquals(3L, result);
        assertEquals(1L, TenantContext.get());
        assertTrue(TenantContext.isIgnore());
    }

    @Test
    void runWithTenantRestoresPreviousContext() {
        TenantContext.set(1L);

        TenantContext.runWithTenant(2L, () -> assertEquals(2L, TenantContext.get()));

        assertEquals(1L, TenantContext.get());
    }

    @Test
    void callIgnoreRestoresPreviousContext() {
        TenantContext.set(1L);

        Long result = TenantContext.callIgnore(() -> {
            assertEquals(1L, TenantContext.get());
            assertTrue(TenantContext.isIgnore());
            return 3L;
        });

        assertEquals(3L, result);
        assertEquals(1L, TenantContext.get());
        assertFalse(TenantContext.isIgnore());
    }

    @Test
    void runIgnoreRestoresNestedIgnore() {
        TenantContext.setIgnore(true);

        TenantContext.runIgnore(() -> assertTrue(TenantContext.isIgnore()));

        assertTrue(TenantContext.isIgnore());
    }
}
