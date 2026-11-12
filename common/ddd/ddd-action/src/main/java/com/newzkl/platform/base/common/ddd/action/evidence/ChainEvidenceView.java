package com.newzkl.platform.base.common.ddd.action.evidence;

import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 存证展示增强方法标记, 出参对象按 {@link ChainBizNoField} 标注取号, 注入 chain 对象到标注字段同级
 *
 * @author noah
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ChainEvidenceView {
}
