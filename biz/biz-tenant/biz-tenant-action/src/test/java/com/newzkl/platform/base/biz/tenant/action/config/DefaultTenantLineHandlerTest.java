package com.newzkl.platform.base.biz.tenant.action.config;

import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 默认租户 SQL 处理器测试
 *
 * @author KC
 */
class DefaultTenantLineHandlerTest {

    private final TenantTableRegistry registry = mock(TenantTableRegistry.class);

    private final DefaultTenantLineHandler handler = new DefaultTenantLineHandler(registry);

    @AfterEach
    void clear() {
        TenantContext.clear();
    }

    @Test
    void getTenantIdRequiresContext() {
        assertThrows(IllegalStateException.class, handler::getTenantId);
    }

    @Test
    void getTenantIdUsesContext() {
        TenantContext.set(9L);

        assertEquals("9", handler.getTenantId().toString());
    }

    @Test
    void ignoreTableUsesRegistry() {
        when(registry.isTenantTable("supplier")).thenReturn(true);

        assertFalse(handler.ignoreTable("supplier"));
        assertTrue(handler.ignoreTable("tenant"));
    }

    @Test
    void ignoreFlagWins() {
        TenantContext.set(9L);
        TenantContext.setIgnore(true);

        assertTrue(handler.ignoreTable("supplier"));
    }
}
