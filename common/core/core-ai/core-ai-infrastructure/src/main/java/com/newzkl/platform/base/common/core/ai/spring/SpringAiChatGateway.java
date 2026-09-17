package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.ArrayList;
import java.util.List;

/**
 * Spring AI 原生实现的 AiChatGateway（OpenAI 兼容协议，适配中转站）
 *
 * @author KC
 */
public class SpringAiChatGateway implements AiChatGateway {

    private final ChatModel chatModel;

    public SpringAiChatGateway(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @Override
    public Flux<AiChatChunk> stream(AiChatRequest request) {
        Sinks.Many<AiChatChunk> sink = Sinks.many().unicast().onBackpressureBuffer();

        List<Message> messages = toSpringAiMessages(request.messages());
        Prompt prompt = new Prompt(messages);

        chatModel.stream(prompt)
                .subscribe(
                        response -> {
                            String content = response.getResult() != null && response.getResult().getOutput() != null
                                    ? response.getResult().getOutput().getText()
                                    : "";
                            if (content != null && !content.isEmpty()) {
                                sink.tryEmitNext(new AiChatChunk(content, null));
                            }
                        },
                        sink::tryEmitError,
                        () -> {
                            sink.tryEmitNext(new AiChatChunk("", "STOP"));
                            sink.tryEmitComplete();
                        }
                );

        return sink.asFlux();
    }

    @Override
    public String complete(AiChatRequest request) {
        List<Message> messages = toSpringAiMessages(request.messages());
        Prompt prompt = new Prompt(messages);

        ChatResponse response = chatModel.call(prompt);
        return response.getResult() != null && response.getResult().getOutput() != null
                ? response.getResult().getOutput().getText()
                : "";
    }

    private List<Message> toSpringAiMessages(List<AiChatMessage> messages) {
        List<Message> result = new ArrayList<>();
        for (AiChatMessage msg : messages) {
            switch (msg.role()) {
                case SYSTEM -> result.add(new SystemMessage(msg.content()));
                case USER -> result.add(new UserMessage(msg.content()));
                case ASSISTANT -> result.add(new AssistantMessage(msg.content()));
                case TOOL -> result.add(new AssistantMessage(msg.content()));
            }
        }
        return result;
    }
}
