package com.newzkl.platform.base.biz.ai.domain.metering;

/**
 * AI 调用计量 Domain（落 ai_call_log）
 *
 * @author KC
 */
public interface AiMeteringDomain {

    /**
     * 计量一次 chat 调用（写调用日志）
     *
     * @param accountId     账号 ID
     * @param identity      身份
     * @param client        端
     * @param agentType     Agent 类型（AiAgentType.name()）
     * @param callId        单次调用 ID
     * @param sessionId     会话 ID
     * @param promptTokens  输入 token（可为 null）
     * @param outputTokens  输出 token（可为 null）
     * @param durationMs    耗时
     * @param success       是否成功
     * @param errorMessage  错误信息（失败时）
     */
    void recordChat(Long accountId, String identity, String client, String agentType, String callId, String sessionId,
                    Long promptTokens, Long outputTokens, long durationMs, boolean success, String errorMessage);
}
