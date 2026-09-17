package com.newzkl.platform.base.biz.ai.model.selection;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

/**
 * 选品助手对话请求
 *
 * @author KC
 */
@Data
public class SelectionChatReq implements Serializable {
    /** 渠道商账号 ID */
    private Long accountId;
    /** 用户消息 */
    private String message;
    /** 对话历史（多轮） */
    private List<ChatMessage> history;

    @Data
    public static class ChatMessage implements Serializable {
        private String role;  // user / assistant
        private String content;
    }
}