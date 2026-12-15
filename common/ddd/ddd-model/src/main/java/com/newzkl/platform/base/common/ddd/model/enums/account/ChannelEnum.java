package com.newzkl.platform.base.common.ddd.model.enums.account;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

/**
 * 渠道商枚举
 */
@Data
public class ChannelEnum {

    /**
     * 性别
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {
        /** 已注销 */
        DESTROY(-1, "已注销"),
        /** 申请中 */
        APPLY(0, "申请中"),
        /** 已入驻 */
        IN(1, "已入驻"),
        /** 已开通 */
        OPEN(2, "已开通"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 选品范围
     */
    @Getter
    @AllArgsConstructor
    public enum PalletScope implements IEnum<Integer> {
        /** 全平台商品 */
        ALL_PLATFORM(1, "全平台商品"),
        /** 绑定的市场商品 */
        BIND_MARKET(2, "绑定普通市场"),
        BIND_EXCLUSIVE_MARKET(3, "绑定专属市场"),
        BIND_ALL_MARKET(4, "绑定全部市场"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        public boolean tenantOnly() {
            return this == BIND_EXCLUSIVE_MARKET || this == BIND_ALL_MARKET;
        }

        public static PalletScope findByCode(Integer code) {
            if (code == null) {
                return ALL_PLATFORM;
            }
            for (PalletScope palletScope : values()) {
                if (palletScope.getCode().equals(code)) {
                    return palletScope;
                }
            }
            return ALL_PLATFORM;
        }
    }
}
