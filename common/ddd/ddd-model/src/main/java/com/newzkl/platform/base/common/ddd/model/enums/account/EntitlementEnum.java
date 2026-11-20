package com.newzkl.platform.base.common.ddd.model.enums.account;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 账号权益枚举
 *
 * @author KC
 */
public class EntitlementEnum {

    /**
     * 权益状态
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {
        /** 生效中 */
        ACTIVE(1, "生效中"),
        /** 已过期 */
        EXPIRED(2, "已过期"),
        /** 已取消 */
        CANCELLED(3, "已取消"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }
}
