package com.newzkl.platform.base.biz.ai.model.bi;

import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * AI 对话请求
 *
 * @param message   用户消息（必填）
 * @param sessionId 会话 ID（可选，为空或已失效时由服务端新建并在首帧下发）
 * @author KC
 */
public record AiChatReq(
        @NotBlank(message = "message 不能为空")
        String message,

        String sessionId
) {
}
