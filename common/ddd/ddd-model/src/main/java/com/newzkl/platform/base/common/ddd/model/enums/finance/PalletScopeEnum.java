package com.newzkl.platform.base.common.ddd.model.enums.finance;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;

/**
 * 选品范围枚举
 *
 * @author KC
 */
public class PalletScopeEnum implements Serializable {

    /**
     * 选品范围
     */
    @Getter
    @AllArgsConstructor
    public enum Scope implements IEnum<Integer> {
        /** 全平台商品 */
        ALL_PLATFORM(1, "全平台商品"),
        /** 绑定的市场商品 */
        BIND_MARKET(2, "绑定的市场商品"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        public static Scope findByCode(Integer code) {
            if (code == null) {
                return ALL_PLATFORM;
            }
            for (Scope scope : values()) {
                if (scope.getCode().equals(code)) {
                    return scope;
                }
            }
            return ALL_PLATFORM;
        }
    }
}
