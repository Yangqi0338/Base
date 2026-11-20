package com.newzkl.platform.base.common.ddd.model.enums.account;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 权益枚举
 *
 * <p>作为账户域与套餐目录的公共语义, 落在 ddd-model 供跨域契约引用</p>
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
