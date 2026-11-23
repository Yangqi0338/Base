package com.newzkl.platform.base.biz.market.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.base.common.core.mybatis.handler.IEnumCommaListTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.mpe.autofill.annotation.handler.CustomJacksonTypeHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 兑换码批次表索引与字段映射测试
 */
@DisplayName("RedemptionCodeBatchDO 索引与字段映射")
class RedemptionCodeBatchDOIndexTest {

    @Test
    @DisplayName("状态+截止时间索引存在")
    void shouldDeclareStateEndTimeIndex() {
        TableIndex index = findIndex("state_end_time");
        assertArrayEquals(new String[]{"state", "endTime"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    @Test
    @DisplayName("关联套餐索引存在")
    void shouldDeclareRelationIdIndex() {
        TableIndex index = findIndex("relation_id");
        assertArrayEquals(new String[]{"relationId"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    @Test
    @DisplayName("适用对象按逗号拼接存储")
    void shouldPersistApplicableIdentitiesAsCommaList() throws NoSuchFieldException {
        Field field = RedemptionCodeBatchDO.class.getDeclaredField("applicableIdentities");
        TableField tableField = field.getAnnotation(TableField.class);
        assertNotNull(tableField, "applicableIdentities 缺少 @TableField");
        assertEquals(IEnumCommaListTypeHandler.class, tableField.typeHandler());
    }

    @Test
    @DisplayName("关联词列长度为 50")
    void shouldDeclareAssociationWordLength() throws NoSuchFieldException {
        Field field = RedemptionCodeBatchDO.class.getDeclaredField("associationWord");
        ColumnType columnType = field.getAnnotation(ColumnType.class);
        assertNotNull(columnType, "associationWord 缺少 @ColumnType");
        assertEquals(50, columnType.length());
    }

    @Test
    @DisplayName("DO 装配可解析枚举列表列")
    void shouldResolveTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, CustomJacksonTypeHandler.class);

        assertDoesNotThrow(() -> TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(configuration, ""), RedemptionCodeBatchDO.class));
    }

    private TableIndex findIndex(String name) {
        TableIndexes indexes = RedemptionCodeBatchDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes, "RedemptionCodeBatchDO 必须声明 @TableIndexes");
        return Arrays.stream(indexes.value())
                .filter(index -> name.equals(index.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少索引: " + name));
    }
}
