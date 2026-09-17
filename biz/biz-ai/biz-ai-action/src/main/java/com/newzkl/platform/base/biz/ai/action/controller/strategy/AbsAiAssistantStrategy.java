package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * AI 助手策略抽象基类（内置 SSE 提交 + 异常兜底 + StreamHelper 流式 markdown）
 *
 * <p>各具体策略只需重写 {@link #buildSystemPrompt} 提供提示词，
 * 通用的 sse.submit / try-catch / StreamHelper.streamMarkdown 全在本类。
 * <p>BI 助手（非 LLM，直接查库）重写 {@link #doChat} 即可。</p>
 *
 * @author KC
 */
@Slf4j
public abstract class AbsAiAssistantStrategy implements AiAssistantStrategy {

    protected final AiChatGateway chatGateway;

    protected AbsAiAssistantStrategy(AiChatGateway chatGateway) {
        this.chatGateway = chatGateway;
    }

    /**
     * 子类提供 system prompt（LLM 流式场景）
     */
    protected String buildSystemPrompt(Long accountId, AccountEnum.Identity identity, AccountEnum.Client client) {
        return "你是供应链平台的智能助理，用简洁专业的中文回答用户问题。";
    }

    /**
     * 流式对话入口（模板方法）
     * <p>内置 sse.submit + try-catch + 错误处理，子类无需重复。</p>
     */
    @Override
    public void stream(AiSseEmitter sse, String message, Long accountId,
                       AccountEnum.Identity identity, AccountEnum.Client client) throws Exception {
        sse.submit(() -> {
            try {
                doChat(sse, message, accountId, identity, client);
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
    protected void doChat(AiSseEmitter sse, String message, Long accountId,
                          AccountEnum.Identity identity, AccountEnum.Client client) throws Exception {
        String systemPrompt = buildSystemPrompt(accountId, identity, client);
        List<AiChatMessage> messages = List.of(
                new AiChatMessage(AiChatRole.SYSTEM, systemPrompt),
                new AiChatMessage(AiChatRole.USER, message)
        );
        streamMarkdown(sse, messages);
    }

    /**
     * LLM 流式 markdown（内联自原 StreamHelper）
     * <p>delta 增量 + 最终完整 markdown + done，共用。</p>
     */
    protected void streamMarkdown(AiSseEmitter sse, List<AiChatMessage> messages) throws Exception {
        StringBuilder buffer = new StringBuilder();
        chatGateway.stream(AiChatRequest.of(messages))
                .doOnNext(chunk -> {
                    try {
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
                })
                .doOnError(e -> {
                    try {
                        sse.sendError(e.getMessage());
                        sse.sendDone();
                    } catch (Exception ignored) {
                        sse.sendDone();
                    }
                })
                .subscribe();
    }
}
