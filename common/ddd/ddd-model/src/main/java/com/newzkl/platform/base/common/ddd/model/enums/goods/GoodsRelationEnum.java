package com.newzkl.platform.base.common.ddd.model.enums.goods;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author niu
 * @description: 商品关系枚举
 * @date 2023/12/6 14:45
 */
public class GoodsRelationEnum {


    @AllArgsConstructor
    @Getter
    public enum GoodsRelation implements IEnum<Integer> {
        /** 市场-渠道 */
        MARKET_CHANNEL(1, "市场-渠道"),
        /** 市场-商品 */
        MARKET_GOODS(2, "市场-商品"),
        /** 市场-供应商 */
        MARKET_SUPPLIER(3, "市场-供应商"),
        /** 市场-商品分类 */
        MARKET_SPU_CATEGORY(4, "市场-商品分类");

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }
}
