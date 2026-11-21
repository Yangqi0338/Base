package com.newzkl.platform.base.biz.finance.infrastructure.entity;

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
 * 套餐购买记录表索引契约测试
 */
@DisplayName("PackagePurchaseRecordDO 索引")
class PackagePurchaseRecordDOIndexTest {

    @Test
    @DisplayName("账号+客户类型+状态+套餐复合索引存在")
    void shouldDeclareAccountStatePackageIndex() {
        TableIndex index = findIndex("account_state_package");
        assertArrayEquals(new String[]{"accountId", "accountType", "state", "packageId"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    @Test
    @DisplayName("套餐类型普通索引存在")
    void shouldDeclarePackageTypeIndex() {
        TableIndex index = findIndex("package_type");
        assertArrayEquals(new String[]{"packageType"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    private TableIndex findIndex(String name) {
        TableIndexes indexes = PackagePurchaseRecordDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes, "PackagePurchaseRecordDO 必须声明 @TableIndexes");
        return Arrays.stream(indexes.value())
                .filter(index -> name.equals(index.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少索引: " + name));
    }
}
