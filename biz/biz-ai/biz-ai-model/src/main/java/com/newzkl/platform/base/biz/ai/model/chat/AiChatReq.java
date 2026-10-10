package com.newzkl.platform.base.biz.ai.model.chat;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 对话请求
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiChatReq {

    /**
     * 用户消息
     * @ext 必填
     */
    @NotBlank(message = "message 不能为空")
    private String message;

    /**
     * 会话 ID
     * @ext 可选, 为空或已失效时由服务端新建并在首帧下发
     */
    private String sessionId;
}
