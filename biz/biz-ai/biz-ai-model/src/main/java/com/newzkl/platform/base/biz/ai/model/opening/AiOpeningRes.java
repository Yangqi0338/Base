package com.newzkl.platform.base.biz.ai.model.opening;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 开场白响应
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiOpeningRes {

    /**
     * 会话 ID
     * @ext 服务端内存会话, 未登录为 null
     */
    private String sessionId;

    /**
     * Agent 类型前缀
     */
    private String agentType;

    /**
     * 静态开场白文本
     * @ext 不调 AI
     */
    private String opening;
}
