package com.newzkl.platform.base.biz.order.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;

import java.util.stream.Stream;

/**
 * 订单类别 (ext_column1 字典权威)
 *
 * <p>区分普通订单与活动订单 (原订单表活动快照列迁出关联表后的标记维度);
 * 编码与订单表 ext_column1 落库口径一致: 1=普通订单, 2=CCI活动订单 (由 ext_column2 活动ID 推导);
 * 与 {@code OrderEnum.OrderType}(下单类型: 渠道商/C端/礼包) 语义正交</p>
 *
 * @author noah
 */
public enum OrderTypeEnum implements IEnum<Integer> {

    /** 普通订单 */
    NORMAL(1, "普通订单"),
    /** CCI活动订单 */
    ACTIVITY(2, "CCI活动订单"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;

    OrderTypeEnum(Integer code, String value) {
        this.code = code;
        this.value = value;
    }

    @Override
    public Integer getCode() {
        return code;
    }

    @Override
    public String getValue() {
        return value;
    }

    /**
     * 按编码取枚举
     *
     * @param code 编码
     * @return 枚举, 未命中返回 null
     */
    public static OrderTypeEnum getByCode(Integer code) {
        return Stream.of(OrderTypeEnum.values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
