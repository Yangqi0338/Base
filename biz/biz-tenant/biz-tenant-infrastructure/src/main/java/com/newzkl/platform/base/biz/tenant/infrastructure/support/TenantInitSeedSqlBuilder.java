package com.newzkl.platform.base.biz.tenant.infrastructure.support;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.tenant.infrastructure.config.TenantInitProperties;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 租户初始化数据 SQL 构建器
 *
 * <p>从数据库 {@code init_*} 表读取初始化数据，校验其与真实业务表结构一致后，
 * 按 Nacos 规则替换企业字段并生成目标表的 INSERT SQL。</p>
 *
 * <p>约定：{@code init_role} 对应 {@code role}，其余表同理。任何字段差异都会直接抛错，
 * 提示开发者补齐 {@code init_*} 表数据，避免把结构不一致的数据带到客户环境。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantInitSeedSqlBuilder {

    private static final String INIT_PREFIX = "init_";

    private static final String DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z0-9_]+");

    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");

    private static final HexFormat HEX = HexFormat.of();

    private static final Set<String> NUMERIC_TYPES = Set.of(
            "bit", "tinyint", "smallint", "mediumint", "int", "integer",
            "bigint", "float", "double", "decimal", "numeric"
    );

    /**
     * 必需初始化数据表
     */
    private static final List<String> REQUIRED_INIT_TABLES = List.of(
            "init_tenant", "init_dict", "init_account", "init_account_purse",
            "init_channel", "init_role", "init_permission", "init_permission_relation"
    );

    /**
     * 初始化数据写入顺序，未列出的表按表名排在后面
     */
    private static final Map<String, Integer> TABLE_ORDER = tableOrder();

    private static final List<TenantInitProperties.ReplaceRule> DEFAULT_RULES = defaultRules();

    private final JdbcTemplate jdbcTemplate;
    private final TenantInitProperties tenantInitProperties;

    /**
     * 生成所有 init_* 表对应的初始化数据 SQL
     *
     * @param values 替换规则取值
     * @return 初始化数据 SQL
     */
    public String build(Map<TenantInitValue, String> values) {
        List<String> initTables = findInitTables();
        checkRequiredTables(initTables);

        List<TenantInitProperties.ReplaceRule> rules = rules();
        StringBuilder sql = new StringBuilder();
        for (String initTable : initTables) {
            String table = initTable.substring(INIT_PREFIX.length());
            requireTable(table);

            List<ColumnMeta> initColumns = columns(initTable);
            List<ColumnMeta> tableColumns = columns(table);
            ThrowsException.isTrue(tableColumns.isEmpty(), BaseErrorCode.PARAM,
                    String.format("初始化表 %s 对应的业务表 %s 不存在，请确认表名或先启动应用让 AutoTable 建表",
                            initTable, table));
            compareColumns(initTable, table, initColumns, tableColumns);

            List<Map<String, Object>> rows = jdbcTemplate.queryForList("SELECT * FROM `" + initTable + "`");
            if (rows.isEmpty()) {
                ThrowsException.isTrue(REQUIRED_INIT_TABLES.contains(initTable), BaseErrorCode.PARAM,
                        String.format("初始化数据表 %s 没有数据，请补充默认种子数据", initTable));
                log.warn("[TenantInitSeed] 初始化数据表 {} 没有数据，已跳过", initTable);
                continue;
            }
            sql.append("-- ").append(initTable).append(" -> ").append(table)
                    .append(" (").append(rows.size()).append(" rows)\n");
            for (Map<String, Object> row : rows) {
                sql.append(insertSql(table, tableColumns, row, rules, values)).append("\n");
            }
            sql.append("\n");
        }
        return sql.toString();
    }

    private List<String> findInitTables() {
        String sql = "SELECT table_name AS table_name FROM information_schema.tables "
                + "WHERE table_schema = DATABASE() AND table_name LIKE 'init%'";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
        List<String> tables = rows.stream()
                .map(row -> getValue(row, "table_name"))
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .filter(table -> table.startsWith(INIT_PREFIX))
                .collect(Collectors.toCollection(ArrayList::new));
        tables.sort(Comparator
                .comparingInt((String table) -> TABLE_ORDER.getOrDefault(table, Integer.MAX_VALUE))
                .thenComparing(Comparator.naturalOrder()));
        return tables;
    }

    private void checkRequiredTables(List<String> initTables) {
        List<String> missing = REQUIRED_INIT_TABLES.stream()
                .filter(required -> !initTables.contains(required))
                .toList();
        if (!missing.isEmpty()) {
            ThrowsException.exception(BaseErrorCode.PARAM, String.format(
                    "缺少初始化数据表 %s，请参照 Base/resource/sql/tenant/init-seed-tables.sql 创建并补数据",
                    String.join(", ", missing)));
        }
    }

    private List<TenantInitProperties.ReplaceRule> rules() {
        List<TenantInitProperties.ReplaceRule> configured = tenantInitProperties.getReplaceRules();
        if (configured == null || configured.isEmpty()) {
            return DEFAULT_RULES;
        }
        // Nacos 规则优先，未覆盖的字段继续走默认规则
        List<TenantInitProperties.ReplaceRule> rules = new ArrayList<>(configured);
        rules.addAll(DEFAULT_RULES);
        return rules;
    }

    private List<ColumnMeta> columns(String table) {
        requireTable(table);
        String sql = "SELECT column_name AS column_name, column_type AS column_type, "
                + "is_nullable AS is_nullable FROM information_schema.columns "
                + "WHERE table_schema = DATABASE() AND table_name = '" + table + "' "
                + "ORDER BY ordinal_position";
        return jdbcTemplate.queryForList(sql).stream()
                .map(row -> new ColumnMeta(
                        String.valueOf(getValue(row, "column_name")),
                        String.valueOf(getValue(row, "column_type")).toLowerCase(),
                        String.valueOf(getValue(row, "is_nullable"))))
                .toList();
    }

    private void compareColumns(String initTable, String table, List<ColumnMeta> initColumns,
                                List<ColumnMeta> tableColumns) {
        Map<String, ColumnMeta> initMap = toMap(initColumns);
        Map<String, ColumnMeta> tableMap = toMap(tableColumns);
        List<String> differences = new ArrayList<>();

        for (ColumnMeta tableColumn : tableColumns) {
            ColumnMeta initColumn = initMap.get(tableColumn.name());
            if (initColumn == null) {
                differences.add("init 缺少列 " + tableColumn.name() + "(" + tableColumn.type() + ")");
                continue;
            }
            if (!Objects.equals(initColumn.type(), tableColumn.type())) {
                differences.add("列 " + tableColumn.name() + " 类型不一致: init=" + initColumn.type()
                        + ", table=" + tableColumn.type());
            }
            if (!Objects.equals(initColumn.nullable(), tableColumn.nullable())) {
                differences.add("列 " + tableColumn.name() + " 可空性不一致: init=" + initColumn.nullable()
                        + ", table=" + tableColumn.nullable());
            }
        }
        for (ColumnMeta initColumn : initColumns) {
            if (!tableMap.containsKey(initColumn.name())) {
                differences.add("init 多出列 " + initColumn.name() + "(" + initColumn.type() + ")");
            }
        }
        if (!differences.isEmpty()) {
            ThrowsException.exception(BaseErrorCode.PARAM, String.format(
                    "初始化表 %s 与业务表 %s 结构不一致，请补数据/同步结构：%s",
                    initTable, table, String.join("；", differences)));
        }
    }

    private Map<String, ColumnMeta> toMap(List<ColumnMeta> columns) {
        Map<String, ColumnMeta> map = new LinkedHashMap<>(columns.size());
        for (ColumnMeta column : columns) {
            map.put(column.name(), column);
        }
        return map;
    }

    private String insertSql(String table, List<ColumnMeta> columns, Map<String, Object> row,
                             List<TenantInitProperties.ReplaceRule> rules, Map<TenantInitValue, String> values) {
        StringBuilder sql = new StringBuilder("INSERT INTO `").append(table).append("` (");
        sql.append(columns.stream().map(column -> "`" + column.name() + "`").collect(Collectors.joining(", ")));
        sql.append(") VALUES (");
        List<String> literals = new ArrayList<>(columns.size());
        for (ColumnMeta column : columns) {
            RuleValue ruleValue = resolveRule(table, column.name(), row, rules, values);
            literals.add(ruleValue == null
                    ? literal(getValue(row, column.name()), column.type())
                    : ruleLiteral(ruleValue, column.type()));
        }
        sql.append(String.join(", ", literals)).append(");");
        return sql.toString();
    }

    private RuleValue resolveRule(String table, String column, Map<String, Object> row,
                                  List<TenantInitProperties.ReplaceRule> rules,
                                  Map<TenantInitValue, String> values) {
        for (TenantInitProperties.ReplaceRule rule : rules) {
            ThrowsException.isTrue(StrUtil.hasBlank(rule.getTable(), rule.getColumn()),
                    BaseErrorCode.PARAM, "初始化替换规则缺少 table 或 column 配置");
            if (!matches(rule.getTable(), table) || !column.equalsIgnoreCase(rule.getColumn())) {
                continue;
            }
            if (StrUtil.isNotBlank(rule.getConditionColumn())
                    && !Objects.equals(String.valueOf(getValue(row, rule.getConditionColumn())),
                    rule.getConditionValue())) {
                continue;
            }
            if (rule.getValueType() == TenantInitProperties.ValueType.NOW) {
                return new RuleValue("", TenantInitProperties.ValueType.NOW);
            }
            if (rule.getValueType() == TenantInitProperties.ValueType.NULL) {
                return new RuleValue("", TenantInitProperties.ValueType.NULL);
            }
            TenantInitValue code = parseRuleCode(table, column, rule.getRule());
            String value = values.get(code);
            ThrowsException.isTrue(value == null, BaseErrorCode.PARAM,
                    String.format("初始化替换规则 %s.%s 缺少取值 %s", table, column, rule.getRule()));
            ThrowsException.isTrue(rule.getValueType() == TenantInitProperties.ValueType.SQL
                            && StrUtil.isBlank(value), BaseErrorCode.PARAM,
                    String.format("初始化替换规则 %s.%s 的 SQL 取值为空", table, column));
            return new RuleValue(value, rule.getValueType());
        }
        return null;
    }

    private boolean matches(String ruleTable, String table) {
        return "*".equals(ruleTable) || table.equalsIgnoreCase(ruleTable);
    }

    private TenantInitValue parseRuleCode(String table, String column, String rule) {
        try {
            return TenantInitValue.valueOf(rule);
        } catch (IllegalArgumentException | NullPointerException e) {
            ThrowsException.exception(BaseErrorCode.PARAM, String.format(
                    "初始化替换规则 %s.%s 的规则编码 %s 无效，可选值：%s",
                    table, column, rule, String.join(", ", java.util.Arrays.stream(TenantInitValue.values())
                            .map(Enum::name).toList())));
            return null;
        }
    }

    private Object getValue(Map<String, Object> row, String column) {
        if (row.containsKey(column)) {
            return row.get(column);
        }
        return row.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(column))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private String ruleLiteral(RuleValue ruleValue, String type) {
        return switch (ruleValue.type()) {
            case NOW -> "NOW()";
            case NULL -> "NULL";
            case SQL -> ruleValue.value();
            case AUTO -> autoLiteral(ruleValue.value(), type);
        };
    }

    private String autoLiteral(String value, String type) {
        if (isNumeric(type)) {
            ThrowsException.isTrue(!NUMBER.matcher(value).matches(), BaseErrorCode.PARAM,
                    String.format("初始化替换值 %s 不是数字，无法写入 %s 字段", value, type));
            return value;
        }
        return sqlText(value);
    }

    private String literal(Object value, String type) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number number) {
            return number.toString();
        }
        if (value instanceof Boolean bool) {
            return bool ? "1" : "0";
        }
        if (value instanceof byte[] bytes) {
            return "X'" + HEX.formatHex(bytes) + "'";
        }
        if (value instanceof Timestamp timestamp) {
            return "'" + timestamp.toLocalDateTime().format(DateTimeFormatter.ofPattern(DATETIME_PATTERN)) + "'";
        }
        if (value instanceof LocalDateTime dateTime) {
            return "'" + dateTime.format(DateTimeFormatter.ofPattern(DATETIME_PATTERN)) + "'";
        }
        if (value instanceof Date date) {
            return "'" + date.toLocalDate() + "'";
        }
        if (value instanceof LocalDate date) {
            return "'" + date + "'";
        }
        if (value instanceof Time time) {
            return "'" + time.toLocalTime() + "'";
        }
        if (value instanceof LocalTime time) {
            return "'" + time + "'";
        }
        return sqlText(value.toString());
    }

    private boolean isNumeric(String type) {
        return NUMERIC_TYPES.stream().anyMatch(type::startsWith);
    }

    private String sqlText(String value) {
        return "CONVERT(X'" + HEX.formatHex(value.getBytes(StandardCharsets.UTF_8)) + "' USING utf8mb4)";
    }

    private void requireTable(String table) {
        ThrowsException.isTrue(table == null || !IDENTIFIER.matcher(table).matches(), BaseErrorCode.PARAM,
                "非法表名: %s", table);
    }

    private static List<TenantInitProperties.ReplaceRule> defaultRules() {
        List<TenantInitProperties.ReplaceRule> rules = new ArrayList<>();

        rules.add(rule("tenant", "id", TenantInitValue.TENANT_ID));
        rules.add(rule("tenant", "name", TenantInitValue.TENANT_NAME));
        rules.add(rule("tenant", "code", TenantInitValue.TENANT_CODE));
        rules.add(rule("tenant", "request_domain", TenantInitValue.TENANT_DOMAIN));

        rules.add(rule("dict", "value", TenantInitValue.PAGE_UI_CONFIG,
                TenantInitProperties.ValueType.SQL, "code", "1003"));

        rules.add(rule("account", "id", TenantInitValue.ADMIN_ID));
        rules.add(rule("account", "nickname", TenantInitValue.TENANT_NAME));
        rules.add(rule("account", "username", TenantInitValue.ADMIN_USERNAME));
        rules.add(rule("account", "password", TenantInitValue.ADMIN_PASSWORD));

        rules.add(rule("account_purse", "id", TenantInitValue.PURSE_TOTAL_ID, "purse_type", "0"));
        rules.add(rule("account_purse", "id", TenantInitValue.PURSE_PURCHASE_ID, "purse_type", "2"));
        rules.add(rule("account_purse", "account_id", TenantInitValue.TENANT_ID));

        rules.add(rule("channel", "id", TenantInitValue.TENANT_ID));
        rules.add(rule("channel", "name", TenantInitValue.TENANT_NAME));

        rules.add(rule("permission_relation", "id", TenantInitValue.ADMIN_ROLE_RELATION_ID,
                "type", "ACCOUNT_ROLE"));
        rules.add(rule("permission_relation", "source", TenantInitValue.ADMIN_ID, "type", "ACCOUNT_ROLE"));

        rules.add(rule("*", "creator_id", TenantInitValue.ADMIN_ID));
        rules.add(rule("*", "del_flag", TenantInitValue.ZERO));
        rules.add(rule("*", "create_time", TenantInitValue.NOW, TenantInitProperties.ValueType.NOW));
        rules.add(rule("*", "update_time", TenantInitValue.NOW, TenantInitProperties.ValueType.NOW));
        return rules;
    }

    private static TenantInitProperties.ReplaceRule rule(String table, String column, TenantInitValue rule) {
        return rule(table, column, rule, TenantInitProperties.ValueType.AUTO, null, null);
    }

    private static TenantInitProperties.ReplaceRule rule(String table, String column, TenantInitValue rule,
                                                         String conditionColumn, String conditionValue) {
        return rule(table, column, rule, TenantInitProperties.ValueType.AUTO, conditionColumn, conditionValue);
    }

    private static TenantInitProperties.ReplaceRule rule(String table, String column, TenantInitValue rule,
                                                         TenantInitProperties.ValueType valueType) {
        return rule(table, column, rule, valueType, null, null);
    }

    private static TenantInitProperties.ReplaceRule rule(String table, String column, TenantInitValue rule,
                                                         TenantInitProperties.ValueType valueType,
                                                         String conditionColumn, String conditionValue) {
        TenantInitProperties.ReplaceRule replaceRule = new TenantInitProperties.ReplaceRule();
        replaceRule.setTable(table);
        replaceRule.setColumn(column);
        replaceRule.setRule(rule.name());
        replaceRule.setValueType(valueType);
        replaceRule.setConditionColumn(conditionColumn);
        replaceRule.setConditionValue(conditionValue);
        return replaceRule;
    }

    private static Map<String, Integer> tableOrder() {
        Map<String, Integer> order = new LinkedHashMap<>();
        for (int i = 0; i < REQUIRED_INIT_TABLES.size(); i++) {
            order.put(REQUIRED_INIT_TABLES.get(i), i);
        }
        return order;
    }

    private record ColumnMeta(String name, String type, String nullable) {
    }

    private record RuleValue(String value, TenantInitProperties.ValueType type) {
    }
}
