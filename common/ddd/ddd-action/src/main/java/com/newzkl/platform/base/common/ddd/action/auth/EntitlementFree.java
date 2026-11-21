package com.newzkl.platform.base.common.ddd.action.auth;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权益门禁放行标记
 *
 * <p>标注在 controller 类或方法上, 表示该接口不要求当前端存在生效权益;
 * 方法级优先于类级, 与 {@link RequireEntitlement} 同时出现时以方法级为准</p>
 *
 * @author KC
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface EntitlementFree {
}
