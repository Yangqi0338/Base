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
 * 兑换码券码表索引元数据测试
 */
@DisplayName("RedemptionCodeDO 索引")
class RedemptionCodeDOIndexTest {

    @Test
    @DisplayName("券码唯一索引含 delFlag")
    void shouldDeclareUniqueCodeIndex() {
        TableIndex index = findIndex("uk_code");
        assertArrayEquals(new String[]{"code", "delFlag"}, index.fields());
        assertEquals(IndexTypeEnum.UNIQUE, index.type());
    }

    @Test
    @DisplayName("批次+状态组合索引存在")
    void shouldDeclareBatchStateIndex() {
        TableIndex index = findIndex("idx_batch_state");
        assertArrayEquals(new String[]{"batchId", "state"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    @Test
    @DisplayName("批次+账号组合索引存在")
    void shouldDeclareBatchAccountIndex() {
        TableIndex index = findIndex("idx_batch_account");
        assertArrayEquals(new String[]{"batchId", "usedAccountId"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    private TableIndex findIndex(String name) {
        TableIndexes indexes = RedemptionCodeDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes, "RedemptionCodeDO 必须声明 @TableIndexes");
        return Arrays.stream(indexes.value())
                .filter(index -> name.equals(index.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少索引: " + name));
    }
}
