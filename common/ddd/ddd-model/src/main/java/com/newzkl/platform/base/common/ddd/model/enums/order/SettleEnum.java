package com.newzkl.platform.base.common.ddd.model.enums.order;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.stream.Stream;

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
     * 结算明细来源
     *
     * <p>{@code settle_order_item.item_source} 与 {@code settle_record_item.settle_source} 共用本编码:
     * 一行明细要么是商品货款、要么是运费、要么是售后冲正(负额)。结算类型明细查询
     * ({@code /sale/settle/settleTypeList}) 的入参 type 亦取本编码, 故出参文案与前端页签一一对应。</p>
     *
     * <p>落库为整型编码, 不参与 MyBatis 枚举映射, 由 DO/DTO 以 {@link Integer} 承载。</p>
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum ItemSource implements IEnum<Integer> {

        /**
         * 商品货款 (正向)
         */
        GOODS(0, "商品货款"),
        /**
         * 运费 (正向, 供应商发货垫付)
         */
        FREIGHT(1, "运费"),
        /**
         * 售后冲正 (负额, 与 refund_id + sku_id 组成幂等键)
         */
        REVERSE(2, "售后冲正"),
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
        public static ItemSource getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 结算场景
     *
     * <p>{@code settle_order.settle_scene}: 正向行由条件节点(发货/收货/完成)建, 一个 (订单, SPU, 供应商)
     * 一行; 反向行由售后冲正建, 金额为负, 以 {@code reverse_ref}=售后单ID 与正向行区分。
     * 与 {@link RecordType} 一一对应 (正向→正常结算单, 反向→反向结算单), 故结算单归组键含本场景。</p>
     *
     * <p>落库为整型编码, 不参与 MyBatis 枚举映射, 由 DO/DTO 以 {@link Integer} 承载。</p>
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum Scene implements IEnum<Integer> {

        /**
         * 正向待结算
         */
        FORWARD(0, "正向"),
        /**
         * 售后反向冲正
         */
        REVERSE(1, "售后反向"),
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
        public static Scene getByCode(Integer code) {
            return Arrays.stream(values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }

        /**
         * 本场景归入哪种结算单
         *
         * <p>正向行汇成正常结算单, 反向行汇成反向结算单 —— 结算单归组键含场景, 二者一一对应。</p>
         *
         * @return 对应结算单类型
         */
        public RecordType recordType() {
            return this == REVERSE ? RecordType.REVERSE : RecordType.NORMAL;
        }

        /**
         * 由结算单类型反推场景
         *
         * @param recordType 结算单类型; null 按正向处理
         * @return 对应场景
         */
        public static Scene ofRecordType(RecordType recordType) {
            return RecordType.REVERSE == recordType ? REVERSE : FORWARD;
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

    /**
     * 供应商结算节点类型
     *
     * @author KC
     */
    @Getter
    @AllArgsConstructor
    public enum Type {
        /** 订单完成即结算 */
        ORDER_SUCCESS(0, "订单完成"),
        /** 收货完成即结算 */
        RECEIVE(1, "收货完成"),
        /** 订单完成后 N 天结算, N 取 periodSetConfig.orderTypeDay */
        COMPLETE_DELAY(2, "订单完成后N天结算"),
        ;

        @JsonValue
        @EnumValue
        private final Integer code;
        private final String value;

        /**
         * 根据编码获取枚举
         *
         * @param code 编码
         * @return 匹配的枚举, 未匹配返回 null
         */
        public static Type getByCode(Integer code) {
            return Stream.of(Type.values())
                    .filter(it -> it.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
