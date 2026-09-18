package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiTokenApi;
import com.newzkl.platform.base.biz.ai.domain.metering.AiMeteringDomain;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.ai.model.AiTokenUsage;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * AI 助手策略抽象基类（内置 SSE 提交 + 计费预检/事后扣费 + 异常兜底 + 流式 markdown）
 *
 * <p>各具体策略只需重写 {@link #buildSystemPrompt} 提供提示词，
 * 通用的 sse.submit / try-catch / 计量全在本类。
 * <p>BI 助手（非 LLM，直接查库）重写 {@link #doChat} 即可。</p>
 *
 * <p>计费口径：进入时预检（余额 > 0 才放行），完成后按实际 token 扣减，
 * 允许透支（负余额平台承担）。计量失败只打日志，不影响对话。</p>
 *
 * @author KC
 */
@Slf4j
public abstract class AbsAiAssistantStrategy implements AiAssistantStrategy {

    protected final AiChatGateway chatGateway;
    protected final AiTokenApi aiTokenApi;
    protected final AiMeteringDomain meteringDomain;

    protected AbsAiAssistantStrategy(AiChatGateway chatGateway, AiTokenApi aiTokenApi, AiMeteringDomain meteringDomain) {
        this.chatGateway = chatGateway;
        this.aiTokenApi = aiTokenApi;
        this.meteringDomain = meteringDomain;
    }

    /**
     * 子类提供 system prompt（LLM 流式场景）
     */
    protected String buildSystemPrompt(Long accountId, AccountEnum.Identity identity, AccountEnum.Client client) {
        return "你是供应链平台的智能助理，用简洁专业的中文回答用户问题。";
    }

    /**
     * 流式对话入口（模板方法）
     * <p>内置 sse.submit + 算力预检 + try-catch + 错误处理，子类无需重复。</p>
     */
    @Override
    public void stream(AiSseEmitter sse, String message, String sessionId, Long accountId,
                       AccountEnum.Identity identity, AccountEnum.Client client) throws Exception {
        sse.submit(() -> {
            try {
                if (accountId == null) {
                    sse.sendError("请先登录");
                    sse.sendDone();
                    return;
                }
                // 算力预检：余额 > 0 才放行
                if (!aiTokenApi.hasEnough(accountId)) {
                    sse.sendError("AI 算力不足，请先充值后再使用");
                    sse.sendDone();
                    return;
                }
                doChat(sse, message, sessionId, accountId, identity, client);
            } catch (Exception e) {
                log.error("SSE 流式对话异常: agentType={}", agentType(), e);
                try {
                    sse.sendError(e.getMessage());
                    sse.sendDone();
                } catch (Exception ignored) {}
            }
        });
    }

    /**
     * 实际对话逻辑（子类可重写，默认走 LLM 流式）
     */
    protected void doChat(AiSseEmitter sse, String message, String sessionId, Long accountId,
                          AccountEnum.Identity identity, AccountEnum.Client client) throws Exception {
        String systemPrompt = buildSystemPrompt(accountId, identity, client);
        List<AiChatMessage> messages = List.of(
                new AiChatMessage(AiChatRole.SYSTEM, systemPrompt),
                new AiChatMessage(AiChatRole.USER, message)
        );
        streamMarkdown(sse, messages, sessionId, accountId, identity, client);
    }

    /**
     * LLM 流式 markdown（delta 增量 + 最终完整 markdown + done），完成/失败后自动计量扣费
     */
    protected void streamMarkdown(AiSseEmitter sse, List<AiChatMessage> messages, String sessionId,
                                  Long accountId, AccountEnum.Identity identity, AccountEnum.Client client) throws Exception {
        StringBuilder buffer = new StringBuilder();
        AtomicReference<AiTokenUsage> usageRef = new AtomicReference<>();
        long start = System.currentTimeMillis();

        chatGateway.stream(AiChatRequest.of(messages))
                .doOnNext(chunk -> {
                    try {
                        if (chunk.usage() != null) {
                            usageRef.set(chunk.usage());
                        }
                        String content = chunk.content() != null ? chunk.content() : "";
                        if (!content.isEmpty()) {
                            buffer.append(content);
                            sse.sendDelta(content);
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                })
                .doOnComplete(() -> {
                    try {
                        sse.sendMarkdown(buffer.toString());
                        sse.sendDone();
                    } catch (Exception e) {
                        sse.sendDone();
                    }
                    meter(sessionId, accountId, identity, client, usageRef.get(),
                            System.currentTimeMillis() - start, true, null);
                })
                .doOnError(e -> {
                    try {
                        sse.sendError(e.getMessage());
                        sse.sendDone();
                    } catch (Exception ignored) {
                        sse.sendDone();
                    }
                    meter(sessionId, accountId, identity, client, usageRef.get(),
                            System.currentTimeMillis() - start, false, e.getMessage());
                })
                .subscribe();
    }

    /**
     * 计量落账（ai_call_log + AiToken 扣减，失败不影响对话）
     */
    protected void meter(String sessionId, Long accountId, AccountEnum.Identity identity, AccountEnum.Client client,
                         AiTokenUsage usage, long durationMs, boolean success, String errorMessage) {
        try {
            meteringDomain.recordChat(accountId,
                    identity != null ? identity.name() : null,
                    client != null ? client.name() : null,
                    agentType().name(), sessionId,
                    usage != null ? usage.promptTokens() : null,
                    usage != null ? usage.completionTokens() : null,
                    durationMs, success, errorMessage);
        } catch (Exception e) {
            log.warn("AI 计量失败（不影响主流程）: agentType={}, {}", agentType(), e.getMessage());
        }
    }
}
