package com.newzkl.platform.base.common.ddd.model.enums.order;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 结算枚举
 */
public class SettleEnum {
    /**
     * 结算订单节点
     *
     * <p>订单生命周期中会触发待结算订单落库/更新的节点; 每个节点先 upsert
     * {@code settle_order}(+item), 再按归属日期把金额追加到对应结算单。</p>
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum Node implements IEnum<Integer> {

        /**
         * 下单 (建单): 仅建待结算订单容器, 无金额明细
         */
        CREATE(0, "下单"),
        /**
         * 支付成功: 更新节点, 结算类型/归属日期以后续条件节点为准
         */
        PAID(1, "支付成功"),
        /**
         * 发货: 写运费明细 (运费归供应商, 发货垫付)
         */
        DELIVER(2, "发货"),
        /**
         * 收货: 写商品明细; RECEIVE 类型当天到期
         */
        RECEIVE(3, "收货"),
        /**
         * 完成: 写/补商品明细; ORDER_SUCCESS 当天到期, COMPLETE_DELAY 完成后 N 天到期
         */
        COMPLETE(4, "完成"),
        /**
         * 取消: 撤销未结算待结算订单
         */
        CANCEL(5, "取消"),
        /**
         * 售后: 未结算撤销 / 已结算生成次日反向待结算
         */
        REFUND(6, "售后"),
        ;

        /**
         * 节点编码
         */
        @JsonValue
        @EnumValue
        private final Integer code;
        /**
         * 节点名称
         */
        private final String value;

        /**
         * 按编码匹配
         *
         * @param code 节点编码
         * @return 匹配的枚举, 未匹配返回 null
         */
        public static Node getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 结算单类型
     *
     * <p>区分正常结算单与售后冲正产生的反向结算单。反向结算单金额为负,
     * 通过 {@code reverse_of_record_id} 关联原结算单, 二者净额即为实际应结额。
     * 落库为 {@code settle_record.record_type} 整型编码, 不参与 MyBatis 枚举映射,
     * 由 DO/DTO 以 {@link Integer} 承载。</p>
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum RecordType implements IEnum<Integer>  {

        /**
         * 正常结算单 (商品/运费正向汇总)
         */
        NORMAL(0, "正常结算单"),
        /**
         * 反向结算单 (售后冲正, 金额为负)
         */
        REVERSE(1, "反向结算单"),
        ;

        /**
         * 落库编码
         */
        @JsonValue
        @EnumValue
        private final Integer code;
        /**
         * 中文描述
         */
        private final String value;

        /**
         * 按编码匹配枚举
         *
         * @param code 落库编码
         * @return 匹配的枚举, 未匹配返回 null
         */
        public static RecordType getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 退款时点对应的结算状态
     *
     * <p>售后通过时按该状态决定供应商侧动作:
     * {@link #NONE} 无动作; {@link #WAIT_SETTLE} 撤销待结算行;
     * {@link #SETTLED} 生成次日反向结算单 (见 {@code createReverseSettle})。</p>
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {

        /**
         * 无结算单: 该订单/SKU 尚无任何待结算或结算记录
         */
        NONE(0, "无结算单"),
        /**
         * 待结算: 存在 settle_state=0 的待结算行, 尚未生成结算单
         */
        WAIT_SETTLE(1, "待结算"),
        /**
         * 已结算: 存在 settle_state=1 且已关联结算单的待结算行
         */
        SETTLED(2, "已结算"),
        ;

        /**
         * 状态编码
         */
        @JsonValue
        @EnumValue
        private final Integer code;
        /**
         * 中文描述
         */
        private final String value;

        /**
         * 按编码匹配枚举
         *
         * @param code 状态编码
         * @return 匹配的枚举, 未匹配返回 null
         */
        public static State getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
