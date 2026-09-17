package com.newzkl.platform.base.biz.ai.model.document;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 元数据字段标记（不过 Embedding，用于过滤/展示）
 * <p>标注在 Document 实体的 record component 上，表示该字段存入 Qdrant payload 但不参与向量化。</p>
 *
 * @param value AI 使用提示（字段语义，如"供应商账号 ID"）
 * @param id    是否为 Qdrant point ID（主键），默认 false
 * @author KC
 */
@Target(ElementType.RECORD_COMPONENT)
@Retention(RetentionPolicy.RUNTIME)
public @interface MetaField {
    String value();
    boolean id() default false;
}
