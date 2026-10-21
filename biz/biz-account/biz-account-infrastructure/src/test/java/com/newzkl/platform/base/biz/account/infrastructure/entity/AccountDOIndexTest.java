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
 * 账号表手机号组合索引元数据测试
 *
 * <p>注册判重/登录/改绑手机号均按 (phone, client) 查询, 组合索引以 phone 为最左列,
 * 同时可覆盖单列手机号查询; 这里断言注解声明未被误改。
 *
 * @author KC
 */
@DisplayName("AccountDO phone 组合索引")
class AccountDOIndexTest {

    @Test
    @DisplayName("存在 phone 最左的 (phone, client) 组合索引")
    void shouldDeclarePhoneClientCompositeIndex() {
        TableIndexes indexes = AccountDO.class.getAnnotation(TableIndexes.class);
        assertNotNull(indexes, "AccountDO 必须声明 @TableIndexes");

        TableIndex phoneClient = Arrays.stream(indexes.value())
                .filter(index -> "phone_client".equals(index.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("缺少 phone_client 组合索引"));

        assertArrayEquals(new String[]{"phone", "client"}, phoneClient.fields(),
                "组合索引必须以 phone 为最左列, 其次 client");
        assertEquals(IndexTypeEnum.NORMAL, phoneClient.type(),
                "手机号组合索引不唯一 (用户名/手机号唯一约束由应用层判重承担)");
    }
}
