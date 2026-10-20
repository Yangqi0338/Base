package com.newzkl.platform.base.common.ddd.model.enums.course;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 课程枚举
 * @author fang
 */
public class CourseEnum {
    /**
     * 课程购买支付状态
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum PurchasePayStateEnum {

        /**
         * 待支付
         */
        PENDING(0, "待支付"),

        /**
         * 支付成功
         */
        SUCCESS(1, "支付成功"),

        /**
         * 支付失败
         */
        FAIL(2, "支付失败");

        /**
         * 状态码
         */
        @EnumValue
        @JsonValue
        private final Integer code;

        /**
         * 状态描述
         */
        private final String desc;

        /**
         * 按状态码取描述
         *
         * @param code 状态码
         * @return 状态描述, 未知返回"未知状态"
         */
        public static String descOf(Integer code) {
            if (code == null) {
                return "未知状态";
            }
            for (PurchasePayStateEnum e : values()) {
                if (e.code.equals(code)) {
                    return e.desc;
                }
            }
            return "未知状态";
        }
    }
}
