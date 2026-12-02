package com.newzkl.platform.base.common.ddd.model.enums.market;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 裂变配置枚举
 *
 * @author noah
 */
public class FissionEnum {

    /**
     * 裂变角色
     *
     * <p>编码 0-6 为固定契约, 顺序即后台展示顺序; 显示名称由裂变配置维护</p>
     */
    @Getter
    @AllArgsConstructor
    public enum Role implements IEnum<Integer> {
        /** 下单人 */
        ORDER_USER(0, "下单人", "报单者"),
        /** 直接上级 */
        DIRECT_PARENT(1, "直接上级", "直接上级"),
        /** 间接上级 */
        INDIRECT_PARENT(2, "间接上级", "间接上级"),
        /** 三代 */
        GENERATION_THIRD(3, "三代", "三级"),
        /** 四代 */
        GENERATION_FOURTH(4, "四代", "四级"),
        /** 店主 */
        STORE_OWNER(5, "店主", "店主"),
        /** 店主的上级为店主 */
        STORE_OWNER_PARENT(6, "店主的上级为店主", "间接店主"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
        private final String defaultDisplayName;

        /**
         * 通过编码获取角色
         *
         * @param code 角色编码
         * @return 角色, 未知编码返回 null
         */
        public static Role getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
