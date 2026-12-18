package com.newzkl.platform.base.biz.tenant.action.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 租户表注册表测试
 *
 * @author KC
 */
class TenantTableRegistryTest {

    @Test
    void scansAnnotatedTables() {
        TenantTableRegistry registry = new TenantTableRegistry(
                "com.newzkl.platform.base.biz.tenant.action.config");

        assertTrue(registry.isTenantTable("tenant_test_table"));
        assertFalse(registry.isTenantTable("tenant"));
    }
}
