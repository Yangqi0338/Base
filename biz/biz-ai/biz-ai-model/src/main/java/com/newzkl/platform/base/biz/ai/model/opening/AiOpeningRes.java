package com.newzkl.platform.base.biz.ai.model.opening;

/**
 * AI 开场白响应
 *
 * @param sessionId 服务端分配的会话 ID（雪花，无状态，仅作日志关联）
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
