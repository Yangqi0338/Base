package com.newzkl.platform.base.biz.ai.infrastructure.entity;

import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 提示词模板表索引与类型列移除测试
 */
class PromptTemplateDOIndexTest {

    @Test
    void declaresNoTemplateTypeField() {
        boolean hasType = Arrays.stream(PromptTemplateDO.class.getDeclaredFields())
                .map(Field::getName)
                .anyMatch("type"::equals);

        assertFalse(hasType, "PromptTemplateDO 不应再有 type 字段");
    }

    @Test
    void declaresUniqueTemplateCodeIndex() {
        TableIndex index = findIndex("code");

        assertArrayEquals(new String[]{"templateCode"}, index.fields());
        assertEquals(IndexTypeEnum.UNIQUE, index.type());
    }

    @Test
    void declaresGloballyUniqueNameIndex() {
        TableIndex index = findIndex("name");

        assertArrayEquals(new String[]{"name", "delFlag"}, index.fields());
        assertEquals(IndexTypeEnum.UNIQUE, index.type());
    }

    @Test
    void declaresStatusSortIndex() {
        TableIndex index = findIndex("status_sort");

        assertArrayEquals(new String[]{"status", "delFlag", "sort", "id"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    private TableIndex findIndex(String name) {
        TableIndexes indexes = PromptTemplateDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes, "PromptTemplateDO 必须声明 @TableIndexes");
        return Arrays.stream(indexes.value())
                .filter(index -> name.equals(index.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少索引: " + name));
    }
}
