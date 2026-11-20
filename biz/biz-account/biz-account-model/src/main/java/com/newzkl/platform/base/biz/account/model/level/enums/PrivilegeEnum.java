package com.newzkl.platform.base.biz.account.model.level.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 权益枚举
 *
 * @author KC
 */
public class PrivilegeEnum {

    /**
     * 权益场景
     */
    @Getter
    @AllArgsConstructor
    public enum PlanType implements IEnum<String> {
        /** 企业服务 */
        ENTERPRISE_SERVICE("enterprise_service", "企业服务"),
        /** 会员权益 */
        VIP("vip", "会员权益"),
        ;

        @EnumValue
        @JsonValue
        private final String code;
        private final String value;
    }
}
