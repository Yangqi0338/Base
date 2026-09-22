package com.newzkl.platform.base.common.ddd.model.enums.account;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

/**
 * 渠道商枚举
 */
@Data
public class ChannelEnum {

    /**
     * 性别
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {
        /** 已注销 */
        DESTROY(-1, "已注销"),
        /** 申请中 */
        APPLY(0, "申请中"),
        /** 已入驻 */
        IN(1, "已入驻"),
        /** 已开通 */
        OPEN(2, "已开通"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

}
