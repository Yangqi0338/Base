package com.newzkl.platform.base.biz.account.infrastructure.entity;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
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
 * 等级表模型契约测试
 *
 * <p>等级模板以 (端, 权益场景, 级别) 为业务唯一键, 这里断言字段类型与唯一索引声明未被误改
 *
 * @author KC
 */
@DisplayName("LevelDO 通用权益等级模型")
class LevelDOIndexTest {

    @Test
    @DisplayName("端字段为 AccountEnum.Client, 场景字段为 PrivilegeEnum.PlanType")
    void shouldDeclareClientAndPlanType() throws NoSuchFieldException {
        assertEquals(AccountEnum.Client.class, LevelDO.class.getDeclaredField("type").getType());
        assertEquals(PrivilegeEnum.PlanType.class, LevelDO.class.getDeclaredField("planType").getType());
        assertEquals(Integer.class, LevelDO.class.getDeclaredField("value").getType());
    }

    @Test
    @DisplayName("存在 (type, planType, value, delFlag) 唯一索引")
    void shouldDeclarePrivilegeLevelUniqueIndex() {
        TableIndexes indexes = LevelDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes, "LevelDO 必须声明 @TableIndexes");

        TableIndex unique = Arrays.stream(indexes.value())
                .filter(index -> IndexTypeEnum.UNIQUE == index.type())
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少等级模板唯一索引"));

        assertArrayEquals(new String[]{"type", "planType", "value", "delFlag"}, unique.fields(),
                "唯一键必须为端 + 权益场景 + 级别 + 逻辑删除标记");
    }
}
