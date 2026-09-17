package com.newzkl.platform.base.biz.ai.facade.model;

/**
 * AI 对话补全响应（facade 层，只用 JDK 类型）
 *
 * @param content AI 回复内容
 * @param tokens  本次消耗 token 数（input + output）
 * @author KC
 */
public record AiCompletionRes(
        String content,
        long inputTokens,
        long outputTokens
) {
}
