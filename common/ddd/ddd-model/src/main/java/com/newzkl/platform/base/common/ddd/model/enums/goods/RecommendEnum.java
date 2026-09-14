package com.newzkl.platform.base.common.ddd.model.enums.goods;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 推荐位枚举
 */
public class RecommendEnum {

    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {
        /** 好物推荐 */
        GOOD_GOODS(1, "好物推荐"),
        /** 超值团购 */
        GROUP_BUY(2, "超值团购"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }
}
