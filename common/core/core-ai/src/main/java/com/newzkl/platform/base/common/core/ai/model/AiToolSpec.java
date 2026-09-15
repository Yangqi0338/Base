package com.newzkl.platform.base.common.core.ai.model;

/**
 * AI 工具定义（Function Calling 用）
 *
 * @param name        工具名称（英文，LLM 调用时用）
 * @param description 工具描述（给 LLM 看，说明何时调用）
 * @param parameters  参数 JSON Schema 字符串
 * @author KC
 */
public record AiToolSpec(
        String name,
        String description,
        String parameters
) {
}
