package com.newzkl.platform.base.common.ddd.model.enums.content;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 视频枚举
 *
 * @author KC
 */
public class VideoEnum {

    /**
     * 视频类型
     *
     * @author KC
     */
    /**
     * 视频关联状态
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {

        /** 正常关联 */
        NORMAL(1, "正常"),
        /** 无视频关联 */
        UNBOUND(0, "无视频关联"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {

        /** 普通视频 */
        NORMAL(0, "普通视频"),
        /** 商品视频 */
        GOODS_VIDEO(1, "商品视频"),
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
        public static Type getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
