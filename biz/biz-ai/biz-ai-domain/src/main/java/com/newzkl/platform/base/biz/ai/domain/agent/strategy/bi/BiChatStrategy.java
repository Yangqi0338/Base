package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * BI 助理策略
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
    public AiEnum.AgentType agentType() {
        return AiEnum.AgentType.BI_ASSISTANT;
    }

    /**
     * 回答经营问题
     *
     * <p>查询完整判定后增量解读，用量随各轮帧带出供上层计量</p>
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return queryPipeline.answer(req);
    }
}
