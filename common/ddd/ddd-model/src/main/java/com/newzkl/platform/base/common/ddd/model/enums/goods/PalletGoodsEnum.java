package com.newzkl.platform.base.common.ddd.model.enums.goods;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

public class PalletGoodsEnum {
    /**
     * 货盘商品上下架状态枚举
     */
    @Getter
    @AllArgsConstructor
    public enum OutState {
        /** 已下架 */
        OFF_SHELF(0, "已下架"),
        /** 已上架 */
        ON_SHELF(1, "已上架"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String desc;

        public static OutState getByLogicGate(CommonEnum.YesOrNo yesOrNo) {
            return CommonEnum.YesOrNo.YES == yesOrNo ? ON_SHELF : OFF_SHELF;
        }

        public static OutState getByCode(Integer code) {
            return Arrays.stream(values()).filter(it-> it.getCode().equals(code)).findFirst().orElse(OutState.OFF_SHELF);
        }
    }

    /**
     * 货盘 SKU 销售状态枚举
     */
    @Getter
    @AllArgsConstructor
    public enum SkuSalesStatus {
        /** 不可售 */
        UNSALEABLE(0, "不可售"),
        /** 可售 */
        SALEABLE(1, "可售"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String desc;

        public static SkuSalesStatus getByCode(Integer code) {
            if (code == null) {
                return SALEABLE;
            }
            return Arrays.stream(values()).filter(it -> it.getCode().equals(code)).findFirst().orElse(SALEABLE);
        }
    }
}
