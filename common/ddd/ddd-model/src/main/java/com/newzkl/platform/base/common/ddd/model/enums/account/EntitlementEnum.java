package com.newzkl.platform.base.common.ddd.model.enums.account;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 账号权益枚举
 *
 * @author KC
 */
public class EntitlementEnum {

    /**
     * 权益状态
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {
        /** 生效中 */
        ACTIVE(1, "生效中"),
        /** 已过期 */
        EXPIRED(2, "已过期"),
        /** 已取消 */
        CANCELLED(3, "已取消"),
        ;

        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 服务套餐状态
     */
    @Getter
    @AllArgsConstructor
    public enum ServicePackageState implements IEnum<String> {
        /** 未开通 */
        NONE("NONE", "未开通"),
        /** 已开通 */
        ACTIVE("ACTIVE", "已开通"),
        ;

        @EnumValue
        @JsonValue
        private final String code;
        private final String value;
    }

    /**
     * 权益门禁运行模式
     */
    @Getter
    @AllArgsConstructor
    public enum GateMode {
        /** 强制执行 */
        ENFORCE("强制执行"),
        /** 只记录不拦截 */
        LOG("只记录不拦截"),
        /** 关闭 */
        OFF("关闭"),
        ;

        private final String value;
    }
}
