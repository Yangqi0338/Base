package com.newzkl.platform.base.common.ddd.model.enums.market;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * CCI 分销活动枚举
 *
 * @author noah
 */
public class CciActivityEnum {

    /**
     * 活动状态
     *
     * <p>状态机: NOT_START → RUNNING → ENDED, RUNNING/NOT_START 可 PAUSED/恢复,
     * NOT_START/RUNNING 可 INVALID; ENDED/INVALID 终态</p>
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {
        /** 未开始 */
        NOT_START(0, "未开始"),
        /** 进行中 */
        RUNNING(1, "进行中"),
        /** 已结束 */
        ENDED(2, "已结束"),
        /** 已暂停 */
        PAUSED(3, "已暂停"),
        /** 已作废 */
        INVALID(4, "已作废"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 通过 code 获取枚举实例
         *
         * @param code 状态码
         * @return 枚举实例 (未知码返回 null)
         */
        public static State getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 结算节点
     *
     * <p>活动单选一个节点, 订单快照携带该值, 分佣在订单到达对应节点时触发</p>
     */
    @Getter
    @AllArgsConstructor
    public enum SettleNode implements IEnum<Integer> {
        /** 订单支付完成 */
        PAY_FINISH(0, "订单支付完成"),
        /** 订单收货完成 */
        RECEIVED(1, "订单收货完成"),
        /** 交易完成 */
        TRADE_FINISH(2, "交易完成"),
        /** 订单结算完成 */
        SETTLED(3, "订单结算完成"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 通过 code 获取枚举实例
         *
         * @param code 结算节点码
         * @return 枚举实例 (未知码返回 null)
         */
        public static SettleNode getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 售后限制项
     *
     * <p>活动售后限制勾选项, 配置侧以 {@code CciRefundFlags} 布尔 JSON 存储, 订单快照以 code list 落
     * {@code refundLimitList}, 取消/售后拦截按订单快照按项判断</p>
     */
    @Getter
    @AllArgsConstructor
    public enum RefundFlag implements IEnum<Integer> {
        /** 支付完成后不支持取消订单 */
        NO_CANCEL(0, "支付完成后不支持取消订单"),
        /** 订单不支持发货仅退款 */
        NO_REFUND_ONLY(1, "订单不支持发货仅退款"),
        /** 订单不支持发起换货 */
        NO_EXCHANGE(2, "订单不支持发起换货"),
        /** 订单不支持发起退货退款 */
        NO_RETURN_REFUND(3, "订单不支持发起退货退款"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 通过 code 获取枚举实例
         *
         * @param code 限制项码
         * @return 枚举实例 (未知码返回 null)
         */
        public static RefundFlag getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 分佣记录入账状态
     */
    @Getter
    @AllArgsConstructor
    public enum CommissionState implements IEnum<Integer> {
        /** 待入账 */
        WAIT_ENTRY(0, "待入账"),
        /** 已入账 */
        ENTERED(1, "已入账"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 通过 code 获取枚举实例
         *
         * @param code 入账状态码
         * @return 枚举实例 (未知码返回 null)
         */
        public static CommissionState getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 活动商品失效标记
     *
     * <p>商品在架联动标记, 与人工移除 (活动商品 state) 解耦: 商品下架联动置失效,
     * 重新上架恢复正常; 活动商品行可见 = state 有效且本标记正常</p>
     */
    @Getter
    @AllArgsConstructor
    public enum GoodsFlag implements IEnum<Integer> {
        /** 正常 */
        NORMAL(1, "正常"),
        /** 失效 (商品已下架) */
        INVALID(0, "失效"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 通过 code 获取枚举实例
         *
         * @param code 标记码
         * @return 枚举实例 (未知码返回 null)
         */
        public static GoodsFlag getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 奖励配置单位
     *
     * <p>佣金奖励值与 CCI 奖励值的取值口径: PERCENT 按订单实付比例折算, FIXED 直接取配置值;
     * 存量数据缺省口径为佣金 PERCENT / CCI FIXED (与历史计算语义一致)</p>
     */
    @Getter
    @AllArgsConstructor
    public enum AwardUnit implements IEnum<Integer> {
        /** 百分比 (按订单实付 × 值 / 100 折算) */
        PERCENT(1, "百分比"),
        /** 固定值 (直接取配置值) */
        FIXED(2, "固定值"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 通过 code 获取枚举实例
         *
         * @param code 单位码
         * @return 枚举实例 (未知码返回 null)
         */
        public static AwardUnit getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 活动月账单状态
     *
     * <p>账单行随订单支付实时累加生成 (待结算), 运营触发结算确认后置已结算;
     * 当月账单行展示但不可结算, 可结算性由结算接口按结算周期早于当前月校验</p>
     */
    @Getter
    @AllArgsConstructor
    public enum BillState implements IEnum<Integer> {
        /** 待结算 */
        WAIT_SETTLE(0, "待结算"),
        /** 已结算 */
        SETTLED(1, "已结算"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 通过 code 获取枚举实例
         *
         * @param code 账单状态码
         * @return 枚举实例 (未知码返回 null)
         */
        public static BillState getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 账单活动类型
     *
     * <p>月账单行归属的活动类型, 与结算周期 (billMonth) 组成联合唯一索引;
     * 后续新增活动类型账单时扩枚举值, 存量数据缺省为 CCI 分销</p>
     */
    @Getter
    @AllArgsConstructor
    public enum ActivityType implements IEnum<Integer> {
        /** CCI分销活动 */
        CCI(1, "CCI分销"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 通过 code 获取枚举实例
         *
         * @param code 活动类型码
         * @return 枚举实例 (未知码返回 null)
         */
        public static ActivityType getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
