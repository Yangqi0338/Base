package com.newzkl.platform.base.biz.ai.domain.agent;

import com.newzkl.platform.base.biz.ai.domain.metering.AiMeteringDomain;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiTokenUsage;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.concurrent.atomic.AtomicReference;

/**
 * AI Agent 对话领域服务（门面：策略工厂路由 + 会话占用 + 统一计量）
 *
 * <p>由 {@link AiAgentChatStrategyFactory} 按 {@link AiAgentType} 路由到
 * 对应 {@link AiAgentChatStrategy} 实现，新增/替换 Agent 只需增改策略类</p>
 *
 * <p>计量口径：订阅时计时，完成/失败自动落 ai_call_log，失败不影响对话</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAgentChatDomain {

    private final AiAgentChatStrategyFactory strategyFactory;
    private final AiMeteringDomain meteringDomain;
    private final AiSessionDomain sessionDomain;

    /**
     * 流式对话（返回 token 增量流，完成/失败自动计量）
     *
     * <p>订阅时抢占会话回答权，结束（完成/失败/取消）统一释放</p>
     */
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return Flux.defer(() -> {
            sessionDomain.occupy(req.sessionId());
            sessionDomain.activate(req.sessionId());
            long start = System.currentTimeMillis();
            String callId = String.valueOf(SnowflakeGenerator.getSnowflakeId());
            return metered(req, strategyFactory.getStrategy(req.agentType()).chatStream(req), start, callId)
                    .doFinally(signal -> sessionDomain.release(req.sessionId()));
        });
    }

    /**
     * 计量包装（完成/失败自动落 ai_call_log）
     */
    private Flux<AiChatChunk> metered(AiAgentChatReq req, Flux<AiChatChunk> flux, long start, String callId) {
        AtomicReference<AiTokenUsage> usageRef = new AtomicReference<>();
        return flux
                .doOnNext(chunk -> {
                    if (chunk.usage() != null) {
                        usageRef.set(chunk.usage());
                    }
                })
                .doOnComplete(() -> meter(req, callId, usageRef.get(),
                        System.currentTimeMillis() - start, true, null))
                .doOnError(e -> meter(req, callId, usageRef.get(),
                        System.currentTimeMillis() - start, false, e.getMessage()));
    }

    /**
     * 计量落账（失败不影响对话）
     */
    private void meter(AiAgentChatReq req, String callId, AiTokenUsage usage, long durationMs,
                       boolean success, String errorMessage) {
        try {
            meteringDomain.recordChat(req.accountId(),
                    req.identity() != null ? req.identity().name() : null,
                    req.client() != null ? req.client().name() : null,
                    req.agentType().name(), callId, req.sessionId(),
                    usage != null ? usage.promptTokens() : null,
                    usage != null ? usage.completionTokens() : null,
                    durationMs, success, errorMessage);
        } catch (Exception e) {
            log.warn("AI 计量失败（不影响主流程）: agentType={}, {}", req.agentType(), e.getMessage());
        }
    }
}
