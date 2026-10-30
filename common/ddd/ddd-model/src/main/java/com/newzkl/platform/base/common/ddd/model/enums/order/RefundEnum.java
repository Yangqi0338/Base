package com.newzkl.platform.base.common.ddd.model.enums.order;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * @Description: 售后相关枚举
 * @Author: niu
 * @Date: 2023/4/27 17:01
 */
public class RefundEnum {

    @AllArgsConstructor
    @Getter
    public enum RefundType implements IEnum<Integer> {
        /**
         * 仅退款
         */
        MONEY(0, "仅退款"),
        /** 退货退款 */
        MONEY_GOODS(1, "退货退款"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        public static RefundType getByCode(Integer code) {
            if (code == null) {
                return null;
            }
            for (RefundType refundType : RefundType.values()) {
                if (code.equals(refundType.getCode())) {
                    return refundType;
                }
            }
            return null;
        }
    }

    /**
     * 状态
     * !!! 售后中的状态请配置 >= 0 and < 10
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {
        /** 待渠道商审核 */
        CHANNEL_WAIT(0, "待渠道商审核"),
        /** 待供应商审核 */
        SUPPLIER_WAIT(2, "待供应商审核"),
        /** 待提交物流 */
        FREIGHT_WAIT(4, "待提交物流"),
        /** 待确认收货 */
        RECEIVE_WAIT(6, "待确认收货"),
        /** 待平台介入 */
        PLATFORM_WAIT(7, "待平台介入"),
        /** 平台介入中 */
        PLATFORM_ING(8, "平台介入中"),
        /** 退款中 */
        MONEY_ING(9, "退款中"),
        /** 已完成 */
        SUCCESS(10, "已完成"),
        /** 已拒绝 */
        REFUSE(-2, "已拒绝"),
        /** 已关闭 */
        CLOSE(-4, "已关闭"),
        ;

        /**
         * 售后中状态集合
         */
        private static final Set<State> REFUNDING_STATES = Collections.unmodifiableSet(EnumSet.of(
                CHANNEL_WAIT, SUPPLIER_WAIT, FREIGHT_WAIT, RECEIVE_WAIT,
                PLATFORM_WAIT, PLATFORM_ING, MONEY_ING));

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        public static State getByCode(Integer code) {
            if (code == null) {
                return null;
            }
            for (State state : State.values()) {
                if (code.equals(state.getCode())) {
                    return state;
                }
            }
            return null;
        }

        /**
         * 取售后中状态集合
         *
         * <p>仅含进行中的状态, 已完成、已拒绝、已关闭均不属于售后中</p>
         *
         * @return 不可变状态集合
         */
        public static Set<State> getRefundingStates() {
            return REFUNDING_STATES;
        }
    }

    /**
     * 售后操作类型枚举
     * @ext 定义售后流程中所有核心操作类型, 每个类型对应唯一数字 code, 便于接口传输和业务判断
     *
     * @author sijiwang
     */
    @Getter
    @AllArgsConstructor
    public enum RefundOperateTypeEnum implements IEnum<Integer> {
        /** 发起售后 */
        LAUNCH_REFUND(1, "发起售后"),
        /** 渠道商同意 */
        CHANNEL_AGREE(2, "渠道商同意"),
        /** 渠道商拒绝 */
        CHANNEL_REFUSE(3, "渠道商拒绝"),
        /** 渠道商撤销售后 */
        CHANNEL_CANCEL_REFUND(4, "渠道商撤销售后"),
        /** 消费者撤销售后 */
        MEMBER_CANCEL_REFUND(5, "消费者撤销售后"),
        /** 渠道商超时自动同意 */
        CHANNEL_TIMEOUT_AGREE(6, "渠道商超时自动同意"),
        /** 买家超时关闭 */
        BUYER_TIMEOUT_CLOSE(7, "买家超时关闭"),
        /** 供应商超时自动同意 */
        SUPPLIER_TIMEOUT_AGREE(8, "供应商超时自动同意"),
        /** 供应商同意 */
        SUPPLIER_AGREE(9, "供应商同意"),
        /** 供应商拒绝 */
        SUPPLIER_REFUSE(10, "供应商拒绝"),
        /** 买家寄回 */
        BUYER_RETURN_GOODS(11, "买家寄回"),
        /** 供应商确认收货 */
        SUPPLIER_CONFIRM_RECEIPT(12, "供应商确认收货"),
        /** 供应商拒绝收货 */
        SUPPLIER_REFUSE_RECEIPT(13, "供应商拒绝收货"),
        /** 退款成功 */
        REFUND_MONEY_SUCCESS(14, "退款成功"),
        /** 超时退款成功 */
        REFUND_MONEY_TIMEOUT_SUCCESS(15, "超时退款成功"),
        /** 申请平台介入 */
        PLATFORM_WAIT(16, "申请平台介入"),
        /** 平台介入中 */
        PLATFORM_ING(17, "平台介入中"),
        /** 平台裁决通过 */
        PLATFORM_PASS(18, "平台裁决通过"),
        /** 平台裁决驳回 */
        PLATFORM_REJECT(19, "平台裁决驳回");

        /**
         * 操作类型编码
         * @ext 接口传输值
         */
        @EnumValue
        @JsonValue
        private final Integer code;

        /**
         * 操作类型描述
         * @ext 前端展示/日志输出
         */
        private final String value;
    }
}
