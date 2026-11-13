package com.newzkl.platform.base.biz.finance.infrastructure.entity;

import org.dromara.autotable.annotation.ColumnDefault;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 客户账户 DO 赠送槽列定义测试
 *
 * <p>建户 insert 不初始化 term_amount, 列默认值若为 NULL, 自增 SQL
 * {@code term_amount = term_amount + N} 对 NULL 列结果仍为 NULL, 赠送增量静默丢失
 * (流水照写、UPDATE 命中不报错)。列默认值 0 是该缺陷的唯一防线, 以注解元数据为回归哨。</p>
 */
@DisplayName("客户账户 DO 赠送槽列定义")
class AccountPurseDOTermAmountDefaultTest {

    @Test
    @DisplayName("term_amount 列默认值必须为 0, 防 NULL 自增丢赠送增量")
    void termAmount_shouldDefaultZero() {
        ColumnDefault columnDefault = Arrays.stream(AccountPurseDO.class.getDeclaredFields())
                .filter(field -> "termAmount".equals(field.getName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("termAmount 字段不存在"))
                .getAnnotation(ColumnDefault.class);
        assertNotNull(columnDefault, "termAmount 缺少 @ColumnDefault, AutoTable 不会把列默认值修为 0");
        assertEquals("0", columnDefault.value());
    }
}
