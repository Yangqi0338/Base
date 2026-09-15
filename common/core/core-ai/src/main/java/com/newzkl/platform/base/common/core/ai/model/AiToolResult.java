package com.newzkl.platform.base.common.core.ai.model;

/**
 * AI 工具调用结果
 *
 * @param toolName 工具名称
 * @param toolCallId 工具调用 ID（LLM 返回的）
 * @param result   工具执行结果（JSON 字符串）
 * @author KC
 */
public record AiToolResult(
        String toolName,
        String toolCallId,
        String result
) {
}
