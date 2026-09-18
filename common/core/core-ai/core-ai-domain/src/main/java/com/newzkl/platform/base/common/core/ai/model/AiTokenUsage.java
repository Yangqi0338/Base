package com.newzkl.platform.base.common.core.ai.model;

/**
 * AI 调用的 token 用量
 *
 * @param promptTokens     输入 token 数
 * @param completionTokens 输出 token 数
 * @param totalTokens      总 token 数
 * @author KC
 */
public record AiTokenUsage(
        Long promptTokens,
        Long completionTokens,
        Long totalTokens
) {
}
