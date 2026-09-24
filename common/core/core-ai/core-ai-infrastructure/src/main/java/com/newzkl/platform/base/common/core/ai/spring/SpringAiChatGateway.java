package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.ai.model.AiTokenUsage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Spring AI 原生实现的 AiChatGateway（OpenAI 兼容协议，适配百炼 DashScope）
 *
 * <p>流式实现直接变换 chatModel.stream() 返回的 Flux，不做 Flux.create() 桥接，
 * 避免异步 subscribe 导致的时序问题（SseEmitter 提前关闭）。</p>
 *
 * @author KC
 */
@Slf4j
public class SpringAiChatGateway implements AiChatGateway {

    private final ChatModel chatModel;

    public SpringAiChatGateway(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @Override
    public Flux<AiChatChunk> stream(AiChatRequest request) {
        List<Message> messages = toSpringAiMessages(request.messages());
        Prompt prompt = new Prompt(messages);
        AtomicReference<AiTokenUsage> usageRef = new AtomicReference<>();

        return chatModel.stream(prompt)
                .map(response -> {
                    AiTokenUsage usage = extractUsage(response);
                    if (usage != null) {
                        usageRef.set(usage);
                    }
                    return new AiChatChunk(extractContent(response), null);
                })
                // 末帧需惰性构造：用量在流结束后才就绪，提前构造会取到空值
                .concatWith(Mono.fromSupplier(() -> new AiChatChunk("", "STOP", usageRef.get())));
    }

    @Override
    public AiChatChunk complete(AiChatRequest request) {
        List<Message> messages = toSpringAiMessages(request.messages());
        Prompt prompt = new Prompt(messages);
        ChatResponse response = chatModel.call(prompt);
        return new AiChatChunk(extractContent(response), "STOP", extractUsage(response));
    }

    /**
     * 提取本次响应的 token 用量（无用量信息返回 null）
     */
    private AiTokenUsage extractUsage(ChatResponse response) {
        if (response == null || response.getMetadata() == null || response.getMetadata().getUsage() == null) {
            return null;
        }
        var usage = response.getMetadata().getUsage();
        return new AiTokenUsage(
                usage.getPromptTokens() != null ? usage.getPromptTokens().longValue() : null,
                usage.getCompletionTokens() != null ? usage.getCompletionTokens().longValue() : null,
                usage.getTotalTokens() != null ? usage.getTotalTokens().longValue() : null);
    }

    private String extractContent(ChatResponse response) {
        if (response == null) return "";
        // 路径1: 标准路径
        if (response.getResult() != null && response.getResult().getOutput() != null) {
            String text = response.getResult().getOutput().getText();
            if (text != null && !text.isEmpty()) return text;
        }
        // 路径2: AssistantMessage 的 getText
        if (response.getResult() != null) {
            var output = response.getResult().getOutput();
            if (output instanceof AssistantMessage am) {
                String text = am.getText();
                if (text != null && !text.isEmpty()) return text;
            }
        }
        return "";
    }

    private List<Message> toSpringAiMessages(List<AiChatMessage> messages) {
        List<Message> result = new ArrayList<>();
        for (AiChatMessage msg : messages) {
            switch (msg.role()) {
                case SYSTEM -> result.add(new SystemMessage(msg.content()));
                case USER -> result.add(new UserMessage(msg.content()));
                case ASSISTANT, TOOL -> result.add(new AssistantMessage(msg.content()));
            }
        }
        return result;
    }
}
