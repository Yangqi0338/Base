package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * AI 助手策略接口（按 AiAgentType 分发不同助手实现）
 *
 * @author KC
 */
public interface AiAssistantStrategy {

    /**
     * 支持的 Agent 类型
     */
    AiAgentType agentType();

    /**
     * 流式对话（通过 AiSseEmitter 发送 markdown 格式）
     *
     * @param sse       平台 SSE 发射器
     * @param message   用户消息
     * @param sessionId 会话 ID（/ai/opening 分配，前端透传；用于计量/日志关联）
     * @param accountId 当前账号 ID
     * @param identity  当前身份枚举
     * @param client    当前端枚举
     */
    void stream(AiSseEmitter sse, String message, String sessionId, Long accountId,
                AccountEnum.Identity identity, AccountEnum.Client client) throws Exception;
}
