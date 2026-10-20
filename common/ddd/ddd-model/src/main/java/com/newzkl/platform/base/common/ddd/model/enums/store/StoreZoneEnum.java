package com.newzkl.platform.base.common.ddd.model.enums.store;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 门店专区枚举
 *
 * @author KC
 */
public class StoreZoneEnum {

    /**
     * 专区行类型
     *
     * <p>单表承载专区头与商品快照两类行：专区行 {@code pid=0}，快照行 {@code pid} 指向专区头主键。</p>
     */
    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {
        /** 专区本地数据 */
        LOCAL(0, "专区本地数据"),
        /** 专区商品快照 */
        GOODS(1, "专区商品快照"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }
}
