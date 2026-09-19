package com.newzkl.platform.base.biz.ai.model.opening;

/**
 * AI 开场白响应
 *
 * @param sessionId 会话 ID（服务端内存会话，未登录为 null）
 * @param agentType Agent 类型前缀
 * @param opening   静态开场白文本（不调 AI）
 * @author KC
 */
public record AiOpeningRes(
        String sessionId,
        String agentType,
        String opening
) {
}
