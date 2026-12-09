package com.newzkl.platform.base.biz.tenant.action.config;

import com.newzkl.platform.base.biz.tenant.infrastructure.tenant.TenantTable;
import org.dromara.autotable.core.converter.DatabaseTypeAndLength;
import org.dromara.autotable.core.interceptor.BuildTableMetadataInterceptor;
import org.dromara.autotable.core.strategy.ColumnMetadata;
import org.dromara.autotable.core.strategy.DefaultTableMetadata;
import org.dromara.autotable.core.strategy.TableMetadata;
import org.dromara.autotable.strategy.mysql.data.MysqlColumnMetadata;
import org.dromara.autotable.strategy.mysql.data.MysqlTableMetadata;

/**
 * 租户表 AutoTable 元数据补全
 *
 * <p>对于标注 {@link TenantTable} 的实体，如果字段定义中没有租户列，
 * 自动补上 {@link DefaultTenantLineHandler#getTenantIdColumn()} 返回的列。
 * 这样租户列名只在租户处理器中维护一份，AutoTable 与运行期 SQL 使用同一列名。</p>
 *
 * @author KC
 */
public class TenantTableMetadataInterceptor implements BuildTableMetadataInterceptor {

    private static final String TENANT_COLUMN_TYPE = "bigint";

    private static final String TENANT_COLUMN_COMMENT = "租户ID";

    private final DefaultTenantLineHandler tenantLineHandler;

    public TenantTableMetadataInterceptor(DefaultTenantLineHandler tenantLineHandler) {
        this.tenantLineHandler = tenantLineHandler;
    }

    @Override
    public void intercept(String databaseDialect, TableMetadata tableMetadata) {
        Class<?> entityClass = tableMetadata.getEntityClass();
        if (entityClass == null || !entityClass.isAnnotationPresent(TenantTable.class)) {
            return;
        }
        String tenantColumn = tenantLineHandler.getTenantIdColumn();
        if (tableMetadata instanceof MysqlTableMetadata mysqlTableMetadata) {
            ensureMysqlColumn(mysqlTableMetadata, tenantColumn);
        } else if (tableMetadata instanceof DefaultTableMetadata defaultTableMetadata) {
            ensureDefaultColumn(defaultTableMetadata, tenantColumn);
        }
    }

    private void ensureMysqlColumn(MysqlTableMetadata tableMetadata, String tenantColumn) {
        if (containsColumn(tableMetadata, tenantColumn)) {
            return;
        }
        MysqlColumnMetadata column = new MysqlColumnMetadata();
        column.setName(tenantColumn);
        column.setComment(TENANT_COLUMN_COMMENT);
        column.setType(new DatabaseTypeAndLength(TENANT_COLUMN_TYPE, null, null, null));
        column.setNotNull(false);
        column.setPrimary(false);
        column.setAutoIncrement(false);
        column.setPosition(tableMetadata.getColumnMetadataList().size() + 1);
        tableMetadata.getColumnMetadataList().add(column);
    }

    private void ensureDefaultColumn(DefaultTableMetadata tableMetadata, String tenantColumn) {
        if (containsColumn(tableMetadata, tenantColumn)) {
            return;
        }
        ColumnMetadata column = new ColumnMetadata();
        column.setName(tenantColumn);
        column.setComment(TENANT_COLUMN_COMMENT);
        column.setType(new DatabaseTypeAndLength(TENANT_COLUMN_TYPE, null, null, null));
        column.setNotNull(false);
        column.setPrimary(false);
        column.setAutoIncrement(false);
        tableMetadata.getColumnMetadataList().add(column);
    }

    private boolean containsColumn(MysqlTableMetadata tableMetadata, String tenantColumn) {
        return tableMetadata.getColumnMetadataList().stream()
                .anyMatch(column -> tenantColumn.equalsIgnoreCase(column.getName()));
    }

    private boolean containsColumn(DefaultTableMetadata tableMetadata, String tenantColumn) {
        return tableMetadata.getColumnMetadataList().stream()
                .anyMatch(column -> tenantColumn.equalsIgnoreCase(column.getName()));
    }
}
