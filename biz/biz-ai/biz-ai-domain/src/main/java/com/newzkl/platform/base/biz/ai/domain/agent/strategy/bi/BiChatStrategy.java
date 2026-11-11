package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * BI 助理策略
 *
 * <p>数据查询与解读流程由 {@link BiQueryPipeline} 承载，行业分析报告由 {@link BiReportPipeline} 承载，
 * 本类只负责 Agent 类型接入与按意图分流</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class BiChatStrategy implements AiAgentChatStrategy {

    private final BiQueryPipeline queryPipeline;
    private final BiReportPipeline reportPipeline;
    private final BiIntentAnalyzer intentAnalyzer;

    @Override
    public AiEnum.AgentType agentType() {
        return AiEnum.AgentType.BI_ASSISTANT;
    }

    /**
     * 回答经营问题
     *
     * <p>行业分析报告仅对供应商端开放：供应商命中报告意图时走报告管线，其余端与其余问题走经营数据查询管线；
     * 查询与报告均在各自管线内增量下发，用量随帧带出供上层计量</p>
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        if (req.getClient() == AccountEnum.Client.SUPPLIER
                && intentAnalyzer.analyze(req.getMessage()) == AiEnum.BiIntent.INDUSTRY_REPORT) {
            return reportPipeline.answer(req);
        }
        return queryPipeline.answer(req);
    }
}
