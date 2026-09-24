package com.newzkl.platform.base.common.ddd.model.enums.store;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

/**
 * 门店样式枚举
 */
@Data
public class StoreStyleEnum {

    //类型
    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {
        OTHERS(0,"其它"),
        DEFAULT(1,"默认"),
        ;
        @JsonValue
        @EnumValue
        private final Integer code;
        private final String value;
    }

    //页面类型
    @Getter
    @AllArgsConstructor
    public enum PageType implements IEnum<String> {
        HOME_PAGE("HOME_PAGE","首页"),
        ;
        @JsonValue
        @EnumValue
        private final String code;
        private final String value;
    }

    /**
     * 门店样式状态
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<String> {
        DEFAULT("default", "默认"),
        DISABLE("disable", "禁用"),
        ENABLE("enable", "启用"),
        ACTIVE("active", "激活"),
        ;
        @JsonValue
        @EnumValue
        private final String code;
        private final String value;
    }

    /**
     * 样板店订单类型
     */
    public enum ModeShopOrderType {

        ORDER("下单"),
        PAY("支付"),
        ;
        private String desc;

        ModeShopOrderType(String desc) {
            this.desc = desc;
        }
    }
}
