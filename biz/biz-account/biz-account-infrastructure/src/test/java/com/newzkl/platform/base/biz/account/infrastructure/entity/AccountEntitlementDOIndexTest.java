package com.newzkl.platform.base.biz.account.infrastructure.entity;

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
 * 账号权益表索引契约测试
 *
 * @author KC
 */
@DisplayName("AccountEntitlementDO 索引")
class AccountEntitlementDOIndexTest {

    @Test
    @DisplayName("账号+端+场景唯一索引含 delFlag")
    void shouldDeclareAccountClientPlanUniqueIndex() {
        TableIndex index = findIndex("uk_account_client_plan");
        assertArrayEquals(new String[]{"accountId", "client", "planType", "delFlag"}, index.fields());
        assertEquals(IndexTypeEnum.UNIQUE, index.type());
    }

    @Test
    @DisplayName("状态+到期时间普通索引存在")
    void shouldDeclareStateEndTimeIndex() {
        TableIndex index = findIndex("state_end_time");
        assertArrayEquals(new String[]{"state", "endTime"}, index.fields());
        assertEquals(IndexTypeEnum.NORMAL, index.type());
    }

    private TableIndex findIndex(String name) {
        TableIndexes indexes = AccountEntitlementDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes, "AccountEntitlementDO 必须声明 @TableIndexes");
        return Arrays.stream(indexes.value())
                .filter(index -> name.equals(index.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少索引: " + name));
    }
}
