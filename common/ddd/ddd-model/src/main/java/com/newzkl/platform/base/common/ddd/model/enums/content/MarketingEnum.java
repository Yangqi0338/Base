package com.newzkl.platform.base.common.ddd.model.enums.content;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 营销枚举
 *
 * @author KC
 */
public class MarketingEnum {

    /**
     * 营销节点类型
     */
    @Getter
    @AllArgsConstructor
    public enum FestivalType implements IEnum<Integer> {

        /** 节日 */
        FESTIVAL(1, "节日"),
        /** 节气 */
        SOLAR_TERM(2, "节气"),
        /** 活动 */
        ACTIVITY(3, "活动"),
        /** 营销节点 */
        MARKETING(4, "营销节点"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按编码取枚举
         *
         * @param code 类型码
         * @return 匹配枚举, 未匹配返回 null
         */
        public static FestivalType getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
