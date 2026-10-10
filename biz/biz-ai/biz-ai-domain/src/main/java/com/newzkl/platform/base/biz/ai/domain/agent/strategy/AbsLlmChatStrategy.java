package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM 流式对话策略基类（系统提示词 + 会话历史 + 用户消息 → LLM 增量流）
 *
 * <p>纯 LLM 对话 Agent 继承本类，
 * 只需提供 {@link #agentType()} 与 {@link #systemPrompt()}</p>
 *
 * @author KC
 */
public abstract class AbsLlmChatStrategy implements AiAgentChatStrategy {

    /** 对外表达规范（所有纯 LLM 助手共用，防止暴露实现细节与系统消极信息） */
    private static final String CLIENT_GUARDRAIL = """

            对外表达规范（必须遵守）：
            - 只输出面向业务用户的结论，不出现英文字段名、表名、类名、接口名、SQL、缓存或会话标识等技术细节
            - 不描述系统内部实现（数据来源、检索与匹配方式、模型、装配情况、日志与报错原文）
            - 不输出风险提示、异常归因、数据质量推测或"需人工核实"类措辞
            - 不提及服务异常、限流、超时等系统状态，无法回答时一句话致歉并给出可行的替代建议
            - 不使用 emoji 与警示符号
            """;

    protected final AiChatGateway chatGateway;

    /** 对话记忆（历史注入与当轮写入） */
    protected final AiChatMemory chatMemory;

    protected AbsLlmChatStrategy(AiChatGateway chatGateway, AiChatMemory chatMemory) {
        this.chatGateway = chatGateway;
        this.chatMemory = chatMemory;
    }

    /**
     * 流式对话（历史注入 + 子类提示词 + 对外表达规范 + 用户消息，直连 LLM）
     *
     * <p>历史取自会话记忆（窗口与截断由记忆实现裁剪），按时间正序插在系统提示词之后
     * <p>本轮问答在流正常结束时成对写入记忆，失败或取消的轮次不写，避免留下孤立消息
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        AiChatMessage userMessage = new AiChatMessage(AiChatRole.USER, req.getMessage());

        List<AiChatMessage> messages = new ArrayList<>();
        messages.add(new AiChatMessage(AiChatRole.SYSTEM, systemPrompt() + CLIENT_GUARDRAIL));
        messages.addAll(chatMemory.history(req.getSessionId()));
        messages.add(userMessage);

        StringBuilder answer = new StringBuilder();
        return chatGateway.stream(AiChatRequest.of(messages))
                .doOnNext(chunk -> {
                    if (chunk.content() != null && !chunk.content().isEmpty()) {
                        answer.append(chunk.content());
                    }
                })
                .doOnComplete(() -> {
                    if (!answer.isEmpty()) {
                        chatMemory.append(req.getSessionId(), List.of(userMessage,
                                new AiChatMessage(AiChatRole.ASSISTANT, answer.toString())));
                    }
                });
    }

    /**
     * 子类提供系统提示词
     */
    protected abstract String systemPrompt();
}
