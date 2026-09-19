package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * LLM 流式对话策略基类（系统提示词 + 用户消息 → LLM 增量流）
 *
 * <p>通用/选品/上品等纯 LLM 对话 Agent 继承本类，
 * 只需提供 {@link #agentType()} 与 {@link #systemPrompt()}</p>
 *
 * @author KC
 */
public abstract class AbsLlmChatStrategy implements AiAgentChatStrategy {

    protected final AiChatGateway chatGateway;

    protected AbsLlmChatStrategy(AiChatGateway chatGateway) {
        this.chatGateway = chatGateway;
    }

    /**
     * 流式对话（子类提示词 + 用户消息，直连 LLM）
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        List<AiChatMessage> messages = List.of(
                new AiChatMessage(AiChatRole.SYSTEM, systemPrompt()),
                new AiChatMessage(AiChatRole.USER, req.message())
        );
        return chatGateway.stream(AiChatRequest.of(messages));
    }

    /**
     * 子类提供系统提示词
     */
    protected abstract String systemPrompt();
}
