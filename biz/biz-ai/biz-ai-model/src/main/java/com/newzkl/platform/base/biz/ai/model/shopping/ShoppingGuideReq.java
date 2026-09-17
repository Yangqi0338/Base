package com.newzkl.platform.base.biz.ai.model.shopping;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

/**
 * 购物导购对话请求
 *
 * @author KC
 */
@Data
public class ShoppingGuideReq implements Serializable {
    /** 会员账号 ID */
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
