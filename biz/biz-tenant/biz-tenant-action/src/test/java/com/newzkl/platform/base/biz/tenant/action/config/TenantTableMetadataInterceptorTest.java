package com.newzkl.platform.base.biz.tenant.action.config;

import org.dromara.autotable.strategy.mysql.data.MysqlColumnMetadata;
import org.dromara.autotable.strategy.mysql.data.MysqlTableMetadata;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * 租户表 AutoTable 元数据补全测试
 *
 * @author KC
 */
class TenantTableMetadataInterceptorTest {

    private final TenantTableRegistry registry = mock(TenantTableRegistry.class);

    private final TenantTableMetadataInterceptor interceptor =
            new TenantTableMetadataInterceptor(new DefaultTenantLineHandler(registry));

    @Test
    void addsTenantColumnForAnnotatedEntity() {
        MysqlTableMetadata metadata = new MysqlTableMetadata(
                TenantTestDO.class, "tenant_test_table", "租户测试表");
        metadata.setColumnMetadataList(new ArrayList<>());

        interceptor.intercept("mysql", metadata);

        assertEquals(1, metadata.getColumnMetadataList().size());
        MysqlColumnMetadata column = metadata.getColumnMetadataList().getFirst();
        assertEquals("tenant_id", column.getName());
        assertEquals("bigint", column.getType().getType());
        assertTrue(!column.isPrimary());
    }

    @Test
    void skipsExistingTenantColumn() {
        MysqlTableMetadata metadata = new MysqlTableMetadata(
                TenantTestDO.class, "tenant_test_table", "租户测试表");
        MysqlColumnMetadata existing = new MysqlColumnMetadata();
        existing.setName("tenant_id");
        metadata.setColumnMetadataList(new ArrayList<>(List.of(existing)));

        interceptor.intercept("mysql", metadata);

        assertEquals(1, metadata.getColumnMetadataList().size());
    }

    @Test
    void ignoresUnannotatedEntity() {
        MysqlTableMetadata metadata = new MysqlTableMetadata(
                TenantTableMetadataInterceptorTest.class, "other_table", "普通表");
        metadata.setColumnMetadataList(new ArrayList<>());

        interceptor.intercept("mysql", metadata);

        assertTrue(metadata.getColumnMetadataList().isEmpty());
    }
}
