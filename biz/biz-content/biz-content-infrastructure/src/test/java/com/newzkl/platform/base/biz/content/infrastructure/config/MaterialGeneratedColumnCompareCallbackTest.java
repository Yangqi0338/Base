package com.newzkl.platform.base.biz.content.infrastructure.config;

import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialDO;
import org.dromara.autotable.core.constants.DatabaseDialect;
import org.dromara.autotable.core.converter.DatabaseTypeAndLength;
import org.dromara.autotable.strategy.mysql.MysqlStrategy;
import org.dromara.autotable.strategy.mysql.data.MysqlColumnMetadata;
import org.dromara.autotable.strategy.mysql.data.MysqlCompareTableInfo;
import org.dromara.autotable.strategy.mysql.data.MysqlTableMetadata;
import org.dromara.autotable.strategy.mysql.data.dbdata.InformationSchemaColumn;
import org.dromara.autotable.strategy.mysql.mapper.MysqlTablesMapper;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

/**
 * 生成列伪类型差异过滤与真实变更保护
 *
 * @author KC
 */
class MaterialGeneratedColumnCompareCallbackTest {

    private static final String DECLARED_TYPE = "tinyint GENERATED ALWAYS AS (IFNULL(biz_type, 0)) STORED";
    private final MaterialGeneratedColumnCompareCallback callback = new MaterialGeneratedColumnCompareCallback();

    @Test
    void removesOnlyEquivalentGeneratedColumnTypeChange() {
        MysqlTableMetadata metadata = metadata();
        MysqlCompareTableInfo original = comparison(metadata);
        MysqlColumnMetadata other = new MysqlColumnMetadata();
        other.setName("url");
        original.addEditColumnMetadata(other);
        InformationSchemaColumn stored = stored("ifnull(`biz_type`,0)");
        try (MockedConstruction<MysqlTablesMapper> database = database(stored);
             MockedConstruction<MysqlStrategy> strategy = comparator(new MysqlCompareTableInfo("material", ""))) {
            callback.afterCompareTable(DatabaseDialect.MySQL, metadata, original);

            assertEquals(1, original.getModifyMysqlColumnMetadataList().size());
            assertEquals("url", original.getModifyMysqlColumnMetadataList().getFirst()
                    .getMysqlColumnMetadata().getName());
            assertEquals(DECLARED_TYPE, metadata.getColumnMetadataList().getFirst().getType().getType());
        }
    }

    @Test
    void keepsChangedGenerationExpression() {
        MysqlTableMetadata metadata = metadata();
        MysqlCompareTableInfo original = comparison(metadata);
        try (MockedConstruction<MysqlTablesMapper> database = database(stored("ifnull(`biz_type`,9)"))) {
            callback.afterCompareTable(DatabaseDialect.MySQL, metadata, original);

            assertEquals(1, original.getModifyMysqlColumnMetadataList().size());
            assertEquals(DECLARED_TYPE, metadata.getColumnMetadataList().getFirst().getType().getType());
        }
    }

    @Test
    void keepsOtherAttributesChangedOnGeneratedColumn() {
        MysqlTableMetadata metadata = metadata();
        MysqlCompareTableInfo original = comparison(metadata);
        MysqlCompareTableInfo attributeChange = comparison(metadata);
        try (MockedConstruction<MysqlTablesMapper> database = database(stored("ifnull(`biz_type`,0)"));
             MockedConstruction<MysqlStrategy> strategy = comparator(attributeChange)) {
            callback.afterCompareTable(DatabaseDialect.MySQL, metadata, original);

            assertEquals(1, original.getModifyMysqlColumnMetadataList().size());
            assertEquals(DECLARED_TYPE, original.getModifyMysqlColumnMetadataList().getFirst()
                    .getMysqlColumnMetadata().getType().getType());
        }
    }

    @Test
    void restoresGeneratedDefinitionWhenComparisonFails() {
        MysqlTableMetadata metadata = metadata();
        MysqlCompareTableInfo original = comparison(metadata);
        try (MockedConstruction<MysqlTablesMapper> database = database(stored("ifnull(`biz_type`,0)"));
             MockedConstruction<MysqlStrategy> strategy = mockConstruction(MysqlStrategy.class,
                     (mock, context) -> when(mock.compareTable(any())).thenThrow(new IllegalStateException("读取失败")))) {
            assertThrows(IllegalStateException.class,
                    () -> callback.afterCompareTable(DatabaseDialect.MySQL, metadata, original));

            assertEquals(DECLARED_TYPE, metadata.getColumnMetadataList().getFirst().getType().getType());
            assertEquals(1, original.getModifyMysqlColumnMetadataList().size());
        }
    }

    private MysqlTableMetadata metadata() {
        MysqlTableMetadata metadata = new MysqlTableMetadata(MaterialDO.class, "material", "");
        MysqlColumnMetadata column = new MysqlColumnMetadata();
        column.setName("biz_type_key");
        column.setType(new DatabaseTypeAndLength(DECLARED_TYPE, null, null, null));
        metadata.setColumnMetadataList(List.of(column));
        return metadata;
    }

    private MysqlCompareTableInfo comparison(MysqlTableMetadata metadata) {
        MysqlCompareTableInfo comparison = new MysqlCompareTableInfo("material", "");
        comparison.addEditColumnMetadata(metadata.getColumnMetadataList().getFirst());
        return comparison;
    }

    private InformationSchemaColumn stored(String expression) {
        InformationSchemaColumn stored = new InformationSchemaColumn();
        stored.setColumnName("biz_type_key");
        stored.setColumnType("tinyint");
        stored.setExtra("STORED GENERATED");
        stored.setGenerationExpression(expression);
        return stored;
    }

    private MockedConstruction<MysqlTablesMapper> database(InformationSchemaColumn stored) {
        return mockConstruction(MysqlTablesMapper.class,
                (mock, context) -> when(mock.findTableEnsembleByTableName(anyString())).thenReturn(List.of(stored)));
    }

    private MockedConstruction<MysqlStrategy> comparator(MysqlCompareTableInfo normalized) {
        return mockConstruction(MysqlStrategy.class,
                (mock, context) -> when(mock.compareTable(any())).thenReturn(normalized));
    }
}
