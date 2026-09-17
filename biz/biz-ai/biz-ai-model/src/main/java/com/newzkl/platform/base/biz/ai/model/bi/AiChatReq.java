package com.newzkl.platform.base.biz.ai.model.bi;

import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * AI 对话请求
 *
 * @param agentType agent 类型枚举（必填）
 * @param message   用户消息（必填）
 * @param sessionId 会话 ID（可选，为空时新建会话）
 * @author KC
 */
public record AiChatReq(
        @NotNull(message = "agentType 不能为空")
        AiAgentType agentType,

        @NotBlank(message = "message 不能为空")
        String message,

        String sessionId
) {
}
