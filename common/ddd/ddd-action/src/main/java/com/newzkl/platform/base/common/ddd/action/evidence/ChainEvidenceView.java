package com.newzkl.platform.base.common.ddd.action.evidence;

import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 区块链存证展示增强方法标记
 *
 * <p>标注在需要回填存证展示字段的 {@code @RestController} 方法上, 切面只拦截本注解标记的方法,
 * 未标注方法零拦截零开销。方法出参内的对象按 {@link ChainBizNoField} 字段/getter 标注取号
 * 反查存证, 在序列化层注入到标注字段同级</p>
 *
 * @author noah
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ChainEvidenceView {
}
