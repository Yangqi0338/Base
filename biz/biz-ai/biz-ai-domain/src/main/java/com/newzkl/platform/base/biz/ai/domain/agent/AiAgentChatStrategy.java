package com.newzkl.platform.base.biz.ai.domain.agent;

import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import reactor.core.publisher.Flux;

/**
 * AI Agent 对话策略接口（各 Agent 类型独立实现，新增 Agent 只需新增实现类）
 *
 * @author KC
 */
public interface AiAgentChatStrategy {

    /**
     * 支持的 Agent 类型
     */
    AiAgentType agentType();

    /**
     * 流式对话（返回 token 增量流，由领域服务统一计量）
     *
     * @param req 对话请求
     */
    Flux<AiChatChunk> chatStream(AiAgentChatReq req);
}
