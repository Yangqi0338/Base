package com.newzkl.platform.base.biz.content.infrastructure.config;

import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import org.dromara.autotable.core.callback.CompareTableFinishCallback;
import org.dromara.autotable.core.constants.DatabaseDialect;
import org.dromara.autotable.core.strategy.CompareTableInfo;
import org.dromara.autotable.core.strategy.TableMetadata;
import org.dromara.autotable.strategy.mysql.MysqlStrategy;
import org.dromara.autotable.strategy.mysql.data.MysqlColumnMetadata;
import org.dromara.autotable.strategy.mysql.data.MysqlCompareTableInfo;
import org.dromara.autotable.strategy.mysql.data.MysqlTableMetadata;
import org.dromara.autotable.strategy.mysql.data.dbdata.InformationSchemaColumn;
import org.dromara.autotable.strategy.mysql.mapper.MysqlTablesMapper;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 消除素材生成列声明与 MySQL 基础类型之间的重复迁移
 *
 * <p>仅在生成表达式一致、其余列属性也无差异时消除伪类型变更，DDL 始终保留完整生成表达式。</p>
 *
 * @author KC
 */
@Component
public class MaterialGeneratedColumnCompareCallback implements CompareTableFinishCallback {

    private static final String COLUMN_NAME = "biz_type_key";
    private static final Pattern GENERATED_TYPE = Pattern.compile(
            "tinyint\\s+GENERATED\\s+ALWAYS\\s+AS\\s*\\((.*)\\)\\s+STORED",
            Pattern.CASE_INSENSITIVE);

    @Override
    public void afterCompareTable(String databaseDialect, TableMetadata tableMetadata,
                                  CompareTableInfo compareTableInfo) {
        if (!DatabaseDialect.MySQL.equals(databaseDialect)
                || tableMetadata.getEntityClass() != MaterialDO.class
                || !(tableMetadata instanceof MysqlTableMetadata mysqlMetadata)
                || !(compareTableInfo instanceof MysqlCompareTableInfo mysqlComparison)) {
            return;
        }
        MysqlColumnMetadata column = mysqlMetadata.getColumnMetadataList().stream()
                .filter(candidate -> COLUMN_NAME.equals(candidate.getName())).findFirst().orElse(null);
        if (column == null || mysqlComparison.getModifyMysqlColumnMetadataList().stream()
                .noneMatch(change -> change.getType() == MysqlCompareTableInfo.ModifyType.MODIFY
                        && COLUMN_NAME.equals(change.getMysqlColumnMetadata().getName()))) {
            return;
        }
        String declaredType = column.getType().getType();
        Matcher generatedType = GENERATED_TYPE.matcher(declaredType);
        if (!generatedType.matches()) {
            return;
        }
        InformationSchemaColumn stored = new MysqlTablesMapper()
                .findTableEnsembleByTableName(mysqlMetadata.getTableName()).stream()
                .filter(candidate -> COLUMN_NAME.equals(candidate.getColumnName())).findFirst().orElse(null);
        if (stored == null || !stored.getColumnType().matches("(?i)tinyint(?:\\(\\d+\\))?")
                || !"STORED GENERATED".equalsIgnoreCase(stored.getExtra())
                || !normalizeExpression(generatedType.group(1))
                        .equals(normalizeExpression(stored.getGenerationExpression()))) {
            return;
        }

        MysqlCompareTableInfo normalized;
        try {
            column.getType().setType("tinyint");
            normalized = new MysqlStrategy().compareTable(mysqlMetadata);
        } finally {
            column.getType().setType(declaredType);
        }
        boolean otherColumnChange = normalized.getModifyMysqlColumnMetadataList().stream()
                .anyMatch(change -> COLUMN_NAME.equals(change.getMysqlColumnMetadata().getName()));
        if (!otherColumnChange) {
            mysqlComparison.getModifyMysqlColumnMetadataList().removeIf(change ->
                    change.getType() == MysqlCompareTableInfo.ModifyType.MODIFY
                            && COLUMN_NAME.equals(change.getMysqlColumnMetadata().getName()));
        }
    }

    /**
     * 统一 MySQL 对无字符串字面量的业务类型表达式所加的标识符引号和空白
     *
     * @param expression 生成表达式
     * @return 可比较的表达式
     */
    private String normalizeExpression(String expression) {
        return expression == null ? "" : expression.replaceAll("[\\s`]", "").toLowerCase(Locale.ROOT);
    }
}
