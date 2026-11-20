package com.newzkl.platform.base.biz.market.infrastructure.entity;

import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 通用套餐表索引元数据测试
 *
 * <p>唯一索引必须含 delFlag(逻辑删除置 NULL 才能让唯一约束在删除后失效);
 * 类型+状态+排序索引服务可售列表过滤与排序</p>
 */
@DisplayName("VirtualPackageDO 索引")
class VirtualPackageDOIndexTest {

    @Test
    @DisplayName("套餐编码唯一索引含 delFlag")
    void shouldDeclareUniquePackageCodeIndex() {
        TableIndex index = findIndex("uk_package_code");
        assertArrayEquals(new String[]{"packageCode", "delFlag"}, index.fields());
        assertEquals(IndexTypeEnum.UNIQUE, index.type());
    }

    @Test
    @DisplayName("类型+名称唯一索引含 delFlag")
    void shouldDeclareUniqueTypeNameIndex() {
        TableIndex index = findIndex("uk_type_name");
        assertArrayEquals(new String[]{"packageType", "packageName", "delFlag"}, index.fields());
        assertEquals(IndexTypeEnum.UNIQUE, index.type());
    }

    @Test
    @DisplayName("类型+状态+排序组合索引存在")
    void shouldDeclareTypeStateSortIndex() {
        TableIndex index = findIndex("type_state_sort");
        assertArrayEquals(new String[]{"packageType", "state", "sort"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    @Test
    @DisplayName("等级ID普通索引存在且非唯一")
    void shouldDeclareLevelIdNormalIndex() {
        TableIndex index = findIndex("level_id");
        assertArrayEquals(new String[]{"levelId"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    private TableIndex findIndex(String name) {
        TableIndexes indexes = VirtualPackageDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes, "VirtualPackageDO 必须声明 @TableIndexes");
        return Arrays.stream(indexes.value())
                .filter(index -> name.equals(index.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少索引: " + name));
    }
}
