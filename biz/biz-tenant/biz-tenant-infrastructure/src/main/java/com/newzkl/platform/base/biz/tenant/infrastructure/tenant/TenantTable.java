package com.newzkl.platform.base.biz.tenant.infrastructure.tenant;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 租户表标记
 *
 * <p>标注在 DO 上，表示该表包含 {@code tenant_id}。租户插件启动时扫描该注解，
 * 只对登记过的表追加租户条件。</p>
 *
 * @author KC
 */
@Documented
@Inherited
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface TenantTable {
}
