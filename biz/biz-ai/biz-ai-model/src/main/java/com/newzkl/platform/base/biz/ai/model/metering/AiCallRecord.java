package com.newzkl.platform.base.biz.ai.model.metering;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 调用记录（一次调用的计量口径）
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiCallRecord {

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 身份
     */
    private String identity;

    /**
     * 端
     */
    private String client;

    /**
     * Agent 类型
     */
    private String agentType;

    /**
     * 单次调用 ID
     */
    private String callId;

    /**
     * 会话 ID
     */
    private String sessionId;

    /**
     * 输入 token
     * @ext 可为空
     */
    private Long promptTokens;

    /**
     * 输出 token
     * @ext 可为空
     */
    private Long outputTokens;

    /**
     * 耗时（毫秒）
     */
    private long durationMs;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 错误信息
     * @ext 失败时
     */
    private String errorMessage;
}
