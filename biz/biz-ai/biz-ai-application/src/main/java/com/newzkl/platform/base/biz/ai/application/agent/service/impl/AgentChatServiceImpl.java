package com.newzkl.platform.base.biz.ai.application.agent.service.impl;

import com.newzkl.platform.base.biz.ai.application.agent.service.AgentChatService;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiCallLogRepository;
import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategyFactory;
import com.newzkl.platform.base.biz.ai.domain.agent.AiSessionDomain;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.metering.AiCallRecord;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiTokenUsage;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * AI Agent 对话用例实现（会话占用、策略路由与调用计量）
 *
 * <p>按 Agent 类型路由到对应策略实现，新增或替换 Agent 无需改动本类</p>
 * <p>计量口径：订阅时开始计时，完成、失败或取消自动落调用日志，计量失败不影响对话</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentChatServiceImpl implements AgentChatService {

    private final AiAgentChatStrategyFactory strategyFactory;
    private final AiSessionDomain sessionDomain;
    private final AiCallLogRepository callLogRepository;

    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return Flux.defer(() -> {
            sessionDomain.occupy(req.getSessionId());
            long start = System.currentTimeMillis();
            String callId = String.valueOf(SnowflakeGenerator.getSnowflakeId());
            return metered(req, Flux.defer(() -> {
                        sessionDomain.activate(req.getSessionId());
                        return strategyFactory.getStrategy(req.getAgentType()).chatStream(req);
                    }), start, callId)
                    .doFinally(signal -> sessionDomain.release(req.getSessionId()));
        });
    }

    /**
     * 记录本轮回答的实际消耗
     *
     * <p>一轮对话可能包含多次 LLM 调用（判定 + 话术等），用量按轮累加后落一条记录
     */
    private Flux<AiChatChunk> metered(AiAgentChatReq req, Flux<AiChatChunk> flux, long start, String callId) {
        AtomicReference<AiTokenUsage> usageRef = new AtomicReference<>();
        AtomicBoolean terminated = new AtomicBoolean();
        return flux
                .doOnNext(chunk -> {
                    if (chunk.usage() != null) {
                        usageRef.updateAndGet(current -> AiTokenUsage.sum(current, chunk.usage()));
                    }
                })
                .doOnComplete(() -> {
                    if (terminated.compareAndSet(false, true)) {
                        meter(req, callId, usageRef.get(), System.currentTimeMillis() - start, true, null);
                    }
                })
                .doOnError(error -> {
                    if (terminated.compareAndSet(false, true)) {
                        meter(req, callId, usageRef.get(), System.currentTimeMillis() - start, false, error.getMessage());
                    }
                })
                .doOnCancel(() -> {
                    if (terminated.compareAndSet(false, true)) {
                        meter(req, callId, usageRef.get(), System.currentTimeMillis() - start, false, "对话已取消");
                    }
                });
    }

    /**
     * 计量落账（失败不影响对话）
     */
    private void meter(AiAgentChatReq req, String callId, AiTokenUsage usage, long durationMs,
                       boolean success, String errorMessage) {
        if (usage == null) {
            log.warn("AI 计量缺少 token 用量: agentType={}, callId={}", req.getAgentType(), callId);
        }
        try {
            callLogRepository.save(new AiCallRecord(
                    req.getAccountId(),
                    req.getIdentity() != null ? req.getIdentity().name() : null,
                    req.getClient() != null ? req.getClient().name() : null,
                    req.getAgentType().name(), callId, req.getSessionId(),
                    usage != null ? usage.promptTokens() : null,
                    usage != null ? usage.completionTokens() : null,
                    durationMs, success, errorMessage));
        } catch (Exception e) {
            log.warn("AI 计量失败（不影响主流程）: agentType={}, {}", req.getAgentType(), e.getMessage());
        }
    }
}
