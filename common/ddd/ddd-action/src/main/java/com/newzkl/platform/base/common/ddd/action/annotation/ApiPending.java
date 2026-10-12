package com.newzkl.platform.base.common.ddd.action.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks an endpoint whose frontend integration status is unresolved.
 *
 * <p>Apifox Helper maps this marker to the {@code pending} API status.
 * It has no runtime routing or availability effect.</p>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.SOURCE)
public @interface ApiPending {
}
