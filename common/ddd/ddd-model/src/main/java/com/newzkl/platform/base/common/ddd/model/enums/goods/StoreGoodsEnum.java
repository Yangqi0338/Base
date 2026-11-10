package com.newzkl.platform.base.common.ddd.model.enums.goods;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

/**
 * 分销相关枚举
 */
@Data
public class StoreGoodsEnum {

    //来源
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {
        /** 上架 */
        LISTED(0, "上架"),
        /** 下架 */
        UNLISTED(1, "下架"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        public static State getState(Integer code) {
            for (State state : State.values()) {
                if (state.getCode().equals(code)) {
                    return state;
                }
            }
            return null;
        }

    }

    /**
     * 下架子状态
     *
     * <p>描述下架原因与是否允许渠道商重新上架；码值沿用旧 State 的下架类状态，
     * 便于存量数据迁移与前端字典复用。</p>
     */
    @Getter
    @AllArgsConstructor
    public enum SubState implements IEnum<Integer> {
        /** 无 */
        NONE(0, "无", true),
        /** 平台下架 */
        PLATFORM_UNLISTED(-1, "平台下架", false),
        /** 渠道商自行下架 */
        CHANNEL_UNLISTED(1, "下架（渠道商自行下架）", true),
        /** 待上架 */
        PENDING_LISTING(2, "待上架", true),
        /** 平台门店下架 */
        PLATFORM_STORE_UNLISTED(3, "平台门店下架", false),
        /** 商品信息变更下架 */
        GOODS_CHANGED_UNLISTED(4, "商品信息变更下架", true),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
        /**
         * 是否允许渠道商上架
         */
        private final boolean canList;

        public static SubState getSubState(Integer code) {
            for (SubState subState : SubState.values()) {
                if (subState.getCode().equals(code)) {
                    return subState;
                }
            }
            return null;
        }
    }


    /**
     * 来源
     * 其余值为市场id
     */
    @Getter
    @AllArgsConstructor
    public enum Source implements IEnum<Long> {
        /** 样板店 */
        MODEL_SHOP(1L, "样板店"),
        /** 商品直铺 */
        GOODS_DISTRIBUTION(2L, "商品直铺"),
        ;
        @EnumValue
        @JsonValue
        private final Long code;
        private final String value;
    }

    /**
     * 类型
     */
    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Long> {
        /** spu */
        SPU(0L, "spu"),
        /** sku */
        SKU(1L, "sku"),
        ;
        @EnumValue
        @JsonValue
        private final Long code;
        private final String value;
    }

}
