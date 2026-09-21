package com.newzkl.platform.base.biz.ai.model.metering;

/**
 * AI 调用记录（一次调用的计量口径）
 *
 * @param accountId    账号 ID
 * @param identity     身份
 * @param client       端
 * @param agentType    Agent 类型
 * @param callId       单次调用 ID
 * @param sessionId    会话 ID
 * @param promptTokens 输入 token（可为空）
 * @param outputTokens 输出 token（可为空）
 * @param durationMs   耗时（毫秒）
 * @param success      是否成功
 * @param errorMessage 错误信息（失败时）
 * @author KC
 */
public record AiCallRecord(
        Long accountId,
        String identity,
        String client,
        String agentType,
        String callId,
        String sessionId,
        Long promptTokens,
        Long outputTokens,
        long durationMs,
        boolean success,
        String errorMessage
) {
}