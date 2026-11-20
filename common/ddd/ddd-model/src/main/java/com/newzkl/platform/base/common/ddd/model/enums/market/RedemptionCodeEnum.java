package com.newzkl.platform.base.common.ddd.model.enums.market;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 兑换码枚举
 *
 * <p>批次状态、券码状态与关联类型作为市场域与账户域的公共语义, 落在 ddd-model</p>
 */
public class RedemptionCodeEnum {

    /**
     * 关联类型
     */
    @Getter
    @AllArgsConstructor
    public enum RelationType implements IEnum<String> {

        /**
         * 企业服务套餐
         */
        ENTERPRISE_SERVICE("enterprise_service", "企业服务套餐"),
        ;

        /**
         * 关联类型编码
         */
        @EnumValue
        @JsonValue
        private final String code;

        /**
         * 关联类型名称
         */
        private final String value;
    }

    /**
     * 批次状态
     */
    @Getter
    @AllArgsConstructor
    public enum BatchState implements IEnum<Integer> {

        /**
         * 活动中
         */
        ACTIVE(1, "活动中"),

        /**
         * 已结束
         */
        ENDED(2, "已结束"),

        /**
         * 已作废
         */
        CANCELLED(3, "已作废"),
        ;

        /**
         * 批次状态编码
         */
        @EnumValue
        @JsonValue
        private final Integer code;

        /**
         * 批次状态名称
         */
        private final String value;
    }

    /**
     * 券码状态
     */
    @Getter
    @AllArgsConstructor
    public enum CodeState implements IEnum<Integer> {

        /**
         * 未使用
         */
        UNUSED(1, "未使用"),

        /**
         * 已使用
         */
        USED(2, "已使用"),

        /**
         * 已过期
         */
        EXPIRED(3, "已过期"),

        /**
         * 已作废
         */
        CANCELLED(4, "已作废"),
        ;

        /**
         * 券码状态编码
         */
        @EnumValue
        @JsonValue
        private final Integer code;

        /**
         * 券码状态名称
         */
        private final String value;
    }
}
