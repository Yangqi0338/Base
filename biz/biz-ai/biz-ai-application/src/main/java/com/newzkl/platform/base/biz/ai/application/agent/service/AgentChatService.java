package com.newzkl.platform.base.biz.ai.application.agent.service;

import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import reactor.core.publisher.Flux;

/**
 * AI Agent 对话用例（会话占用、策略执行与调用计量的编排入口）
 *
 * @author KC
 */
public interface AgentChatService {

    /**
     * 流式对话（返回增量流，完成或失败自动计量）
     *
     * <p>订阅时抢占会话回答权，结束（完成、失败或取消）统一释放</p>
     *
     * @param req 对话请求
     * @return 增量流
     */
    Flux<AiChatChunk> chatStream(AiAgentChatReq req);
}