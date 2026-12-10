package com.newzkl.platform.base.biz.tenant.infrastructure.support;

import com.newzkl.platform.base.biz.tenant.infrastructure.config.TenantInitProperties;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 租户初始化数据 SQL 构建器测试
 *
 * @author KC
 */
class TenantInitSeedSqlBuilderTest {

    private static final List<String> INIT_TABLES = List.of(
            "init_tenant", "init_dict", "init_account", "init_account_purse",
            "init_channel", "init_role", "init_permission", "init_permission_relation"
    );

    @Test
    void build_generatesInsertsAndAppliesRules() {
        TenantInitProperties properties = new TenantInitProperties();
        TenantInitSeedSqlBuilder builder = new TenantInitSeedSqlBuilder(jdbcTemplate(), properties);

        String sql = builder.build(values());

        assertTrue(sql.contains("INSERT INTO `tenant`"));
        assertTrue(sql.contains("INSERT INTO `account`"));
        assertTrue(sql.contains("INSERT INTO `account_purse`"));
        assertTrue(sql.contains("INSERT INTO `channel`"));
        assertTrue(sql.contains("INSERT INTO `permission_relation`"));

        // 管理员 ID 由规则替换，而不是模板里的 1
        assertTrue(accountInsert(sql).contains("VALUES (1001,"));
        // 租户名称/编码/域名走替换规则
        assertTrue(tenantInsert(sql).contains("CONVERT(X'" + hex("租户A") + "' USING utf8mb4)"));
        assertTrue(tenantInsert(sql).contains("CONVERT(X'" + hex("T0001") + "' USING utf8mb4)"));
        // 钱包 account_id 替换为租户 ID
        assertTrue(sql.contains("(5551, 2002, 0,"));
        assertTrue(sql.contains("(5552, 2002, 2,"));
        // 管理员-角色关系的 source 替换为管理员 ID
        assertTrue(sql.contains("(6661, CONVERT(X'" + hex("ACCOUNT_ROLE") + "' USING utf8mb4), CONVERT(X'"
                + hex("1001") + "' USING utf8mb4)"), sql);
        // 页面配置按 SQL 片段写入
        assertTrue(sql.contains("JSON_OBJECT('name'"));
        // 时间列统一写成 NOW()
        assertTrue(sql.contains("NOW()"));
    }

    @Test
    void build_failsWhenRequiredTableMissing() {
        TenantInitProperties properties = new TenantInitProperties();
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForList(anyString())).thenAnswer(invocation -> {
            String sql = invocation.getArgument(0);
            if (sql.contains("information_schema.tables")) {
                return List.of(Map.of("table_name", "init_role"));
            }
            return List.of();
        });

        TenantInitSeedSqlBuilder builder = new TenantInitSeedSqlBuilder(jdbcTemplate, properties);

        BusinessException exception = assertThrows(BusinessException.class, () -> builder.build(values()));
        assertTrue(exception.getMessage().contains("缺少初始化数据表"));
        assertTrue(exception.getMessage().contains("init_account"));
    }

    @Test
    void build_failsWhenStructureMismatch() {
        TenantInitProperties properties = new TenantInitProperties();
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForList(anyString())).thenAnswer(invocation -> {
            String sql = invocation.getArgument(0);
            if (sql.contains("information_schema.tables")) {
                return initTables();
            }
            if (sql.contains("information_schema.columns")) {
                String table = tableOf(sql);
                Map<String, Object> column = column("id", "int", "NO");
                if (table.equals("account")) {
                    column = column("id", "bigint", "NO");
                }
                return List.of(column);
            }
            return List.of(Map.of("id", 1));
        });

        TenantInitSeedSqlBuilder builder = new TenantInitSeedSqlBuilder(jdbcTemplate, properties);

        BusinessException exception = assertThrows(BusinessException.class, () -> builder.build(values()));
        assertTrue(exception.getMessage().contains("结构不一致"));
        assertTrue(exception.getMessage().contains("类型不一致"));
    }

    @Test
    void build_usesConfiguredRuleInsteadOfDefault() {
        TenantInitProperties properties = new TenantInitProperties();
        TenantInitProperties.ReplaceRule rule = new TenantInitProperties.ReplaceRule();
        rule.setTable("account");
        rule.setColumn("id");
        rule.setRule(TenantInitValue.TENANT_ID.name());
        properties.setReplaceRules(List.of(rule));

        TenantInitSeedSqlBuilder builder = new TenantInitSeedSqlBuilder(jdbcTemplate(), properties);

        String sql = builder.build(values());

        assertTrue(accountInsert(sql).contains("VALUES (2002,"));
        // Nacos 规则只覆盖配置的字段，其余字段继续走默认规则
        assertTrue(accountInsert(sql).contains("CONVERT(X'" + hex("租户A") + "' USING utf8mb4)"));
    }

    @Test
    void build_rejectsUnknownRuleCode() {
        TenantInitProperties properties = new TenantInitProperties();
        TenantInitProperties.ReplaceRule rule = new TenantInitProperties.ReplaceRule();
        rule.setTable("account");
        rule.setColumn("id");
        rule.setRule("NOT_EXISTS");
        properties.setReplaceRules(List.of(rule));

        TenantInitSeedSqlBuilder builder = new TenantInitSeedSqlBuilder(jdbcTemplate(), properties);

        BusinessException exception = assertThrows(BusinessException.class, () -> builder.build(values()));
        assertTrue(exception.getMessage().contains("规则编码 NOT_EXISTS 无效"));
    }

    private String accountInsert(String sql) {
        return insertOf(sql, "account");
    }

    private String tenantInsert(String sql) {
        return insertOf(sql, "tenant");
    }

    private String insertOf(String sql, String table) {
        int start = sql.indexOf("INSERT INTO `" + table + "`");
        int end = sql.indexOf(");", start);
        return sql.substring(start, end + 2);
    }

    private JdbcTemplate jdbcTemplate() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForList(anyString())).thenAnswer(invocation -> {
            String sql = invocation.getArgument(0);
            if (sql.contains("information_schema.tables")) {
                return initTables();
            }
            if (sql.contains("information_schema.columns")) {
                return columns(tableOf(sql));
            }
            if (sql.startsWith("SELECT * FROM `init_account_purse`")) {
                return List.of(
                        row(Map.of("id", 1, "account_id", 1, "purse_type", 0, "creator_id", 9)),
                        row(Map.of("id", 2, "account_id", 1, "purse_type", 2, "creator_id", 9)));
            }
            if (sql.startsWith("SELECT * FROM `init_permission_relation`")) {
                return List.of(
                        row(Map.of("id", 1, "type", "ACCOUNT_ROLE", "source", "0", "creator_id", 9)),
                        row(Map.of("id", 2, "type", "ROLE_PERMISSION", "source", "SUPER_ADMIN",
                                "creator_id", 9)));
            }
            if (sql.startsWith("SELECT * FROM `init_tenant`")) {
                return List.of(row(Map.of("id", 1, "name", "模板", "code", "T", "request_domain", "d",
                        "creator_id", 9)));
            }
            if (sql.startsWith("SELECT * FROM `init_dict`")) {
                return List.of(row(Map.of("id", 1003, "code", 1003, "value", "{}", "creator_id", 9)));
            }
            return List.of(row(Map.of("id", 1, "name", "模板", "nickname", "模板", "username", "admin",
                    "password", "pwd", "creator_id", 9)));
        });
        return jdbcTemplate;
    }

    private List<Map<String, Object>> initTables() {
        List<Map<String, Object>> tables = new ArrayList<>();
        INIT_TABLES.forEach(table -> tables.add(Map.of("table_name", table)));
        return tables;
    }

    private List<Map<String, Object>> columns(String table) {
        String realTable = table.startsWith("init_") ? table.substring("init_".length()) : table;
        List<Map<String, Object>> columns = new ArrayList<>();
        columns.add(column("id", "bigint", "NO"));
        switch (realTable) {
            case "tenant" -> {
                columns.add(column("name", "varchar(255)", "YES"));
                columns.add(column("code", "varchar(255)", "YES"));
                columns.add(column("request_domain", "varchar(255)", "YES"));
            }
            case "dict" -> {
                columns.add(column("code", "bigint", "YES"));
                columns.add(column("value", "json", "YES"));
            }
            case "account" -> {
                columns.add(column("nickname", "varchar(255)", "YES"));
                columns.add(column("username", "varchar(255)", "YES"));
                columns.add(column("password", "varchar(255)", "YES"));
            }
            case "account_purse" -> {
                columns.add(column("account_id", "bigint", "YES"));
                columns.add(column("purse_type", "bigint", "YES"));
            }
            case "channel" -> columns.add(column("name", "varchar(255)", "YES"));
            case "permission_relation" -> {
                columns.add(column("type", "varchar(64)", "YES"));
                columns.add(column("source", "varchar(64)", "YES"));
            }
            default -> {
            }
        }
        columns.add(column("creator_id", "bigint", "YES"));
        columns.add(column("create_time", "datetime", "YES"));
        return columns;
    }

    private Map<String, Object> column(String name, String type, String nullable) {
        Map<String, Object> column = new LinkedHashMap<>();
        column.put("column_name", name);
        column.put("column_type", type);
        column.put("is_nullable", nullable);
        return column;
    }

    private Map<String, Object> row(Map<String, Object> values) {
        return new LinkedHashMap<>(values);
    }

    private String tableOf(String sql) {
        int start = sql.indexOf("table_name = '") + "table_name = '".length();
        int end = sql.indexOf('\'', start);
        return sql.substring(start, end);
    }

    private Map<TenantInitValue, String> values() {
        Map<TenantInitValue, String> values = new LinkedHashMap<>();
        values.put(TenantInitValue.TENANT_ID, "2002");
        values.put(TenantInitValue.TENANT_NAME, "租户A");
        values.put(TenantInitValue.TENANT_CODE, "T0001");
        values.put(TenantInitValue.TENANT_DOMAIN, "a.example.com");
        values.put(TenantInitValue.ADMIN_ID, "1001");
        values.put(TenantInitValue.ADMIN_USERNAME, "admin");
        values.put(TenantInitValue.ADMIN_PASSWORD, "$2a$10$hash");
        values.put(TenantInitValue.PURSE_TOTAL_ID, "5551");
        values.put(TenantInitValue.PURSE_PURCHASE_ID, "5552");
        values.put(TenantInitValue.ADMIN_ROLE_RELATION_ID, "6661");
        values.put(TenantInitValue.PAGE_UI_CONFIG, "JSON_OBJECT('name', '租户A', 'path', '')");
        values.put(TenantInitValue.ZERO, "0");
        return values;
    }

    private String hex(String value) {
        return java.util.HexFormat.of().formatHex(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
