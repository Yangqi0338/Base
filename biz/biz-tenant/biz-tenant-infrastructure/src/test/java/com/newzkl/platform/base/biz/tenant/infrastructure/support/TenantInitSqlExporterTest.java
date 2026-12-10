package com.newzkl.platform.base.biz.tenant.infrastructure.support;

import com.newzkl.platform.base.biz.tenant.model.dto.TenantDTO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 租户初始化 SQL 导出器测试
 *
 * @author KC
 */
class TenantInitSqlExporterTest {

    @Test
    void exportsSeedSqlFromInitTables() {
        TenantInitSeedSqlBuilder seedBuilder = mock(TenantInitSeedSqlBuilder.class);
        when(seedBuilder.build(anyMap())).thenReturn("INSERT INTO `tenant` (`id`) VALUES (1);");
        TenantInitSqlExporter exporter = new TenantInitSqlExporter(seedBuilder);

        TenantDTO tenant = new TenantDTO();
        tenant.setId(1L);
        tenant.setName("测试租户");
        tenant.setCode("T000001");
        tenant.setRequestDomain("tenant.example.com");

        String sql = exporter.export(tenant);

        assertTrue(sql.contains("START TRANSACTION"));
        assertTrue(sql.contains("INSERT INTO `tenant`"));
        assertTrue(sql.contains("COMMIT"));
        assertFalse(sql.contains("{{"), "模板占位符必须全部替换");
        assertFalse(sql.contains("CREATE TABLE"), "AutoTable 负责建表，导出脚本不能包含 DDL");
    }
}
