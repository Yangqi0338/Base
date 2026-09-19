package com.newzkl.platform.base.biz.ai.model.agent;

import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * AI Agent 对话请求（domain 入参）
 *
 * @param agentType Agent 类型
 * @param message   用户消息
 * @param sessionId 会话 ID（/ai/opening 分配，前端透传，用于计量/日志关联）
 * @param accountId 当前账号 ID
 * @param identity  当前身份枚举
 * @param client    当前端枚举
 * @author KC
 */
public record AiAgentChatReq(
        AiAgentType agentType,
        String message,
        String sessionId,
        Long accountId,
        AccountEnum.Identity identity,
        AccountEnum.Client client
) {
}
