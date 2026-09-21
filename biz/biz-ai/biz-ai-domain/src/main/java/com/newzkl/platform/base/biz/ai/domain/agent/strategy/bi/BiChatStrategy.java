package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * BI 助理策略（元数据驱动两轮对话，以单个 markdown 结果输出）
 *
 * <p>数据查询与解读流程由 {@link BiQueryPipeline} 承载，本类只负责 Agent 类型的接入</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class BiChatStrategy implements AiAgentChatStrategy {

    private final BiQueryPipeline queryPipeline;

    @Override
    public AiAgentType agentType() {
        return AiAgentType.BI_ASSISTANT;
    }

    /**
     * 两轮对话完成后以单个 markdown 增量输出
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return Flux.defer(() -> Flux.just(new AiChatChunk(queryPipeline.answer(req), "STOP")));
    }
}