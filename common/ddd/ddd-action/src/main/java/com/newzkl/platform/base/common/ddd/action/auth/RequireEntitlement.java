package com.newzkl.platform.base.common.ddd.action.auth;

import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权益门禁要求
 *
 * <p>声明接口所需权益场景与最低等级, 由供应商权益拦截器读取; 未标注时供应商端默认要求
 * 企业服务权益</p>
 *
 * @author KC
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireEntitlement {

    /**
     * 所需权益场景
     *
     * @return 权益场景, 默认企业服务
     */
    PrivilegeEnum.PlanType planType() default PrivilegeEnum.PlanType.ENTERPRISE_SERVICE;

    /**
     * 最低权益等级值
     *
     * @return 等级值, 0 表示只校验存在生效权益
     */
    int minLevel() default 0;
}
