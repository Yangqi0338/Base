package com.newzkl.platform.base.biz.ai.model.document;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 向量检索字段标记（生成 Embedding 的文本源）
 * <p>标注在 Document 实体的 record component 上，表示该字段参与 Embedding 向量化。</p>
 *
 * @param value AI 使用提示（给 LLM 看的字段语义，如"商品标题"）
 * @author KC
 */
@Target(ElementType.RECORD_COMPONENT)
@Retention(RetentionPolicy.RUNTIME)
public @interface EmbedField {
    String value();
}
