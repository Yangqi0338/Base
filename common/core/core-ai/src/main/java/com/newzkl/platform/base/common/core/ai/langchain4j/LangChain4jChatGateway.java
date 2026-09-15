package com.newzkl.platform.base.common.core.ai.langchain4j;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import com.newzkl.platform.base.common.core.ai.config.AiProviderProperties;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import dev.langchain4j.data.message.*;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.ArrayList;
import java.util.List;

/**
 * LangChain4j 实现的 AiChatGateway
 *
 * @author KC
 */
public class LangChain4jChatGateway implements AiChatGateway {

    private final OpenAiStreamingChatModel streamingModel;
    private final OpenAiChatModel chatModel;

    public LangChain4jChatGateway(AiProperties properties) {
        AiProviderProperties chatProps = properties.chat();
        this.streamingModel = LangChain4jModelFactory.createStreamingChatModel(chatProps);
        this.chatModel = LangChain4jModelFactory.createChatModel(chatProps);
    }

    @Override
    public Flux<AiChatChunk> stream(AiChatRequest request) {
        Sinks.Many<AiChatChunk> sink = Sinks.many().unicast().onBackpressureBuffer();

        List<ChatMessage> messages = toLangChain4jMessages(request.messages());

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .build();

        streamingModel.chat(chatRequest, new StreamingChatResponseHandler() {
                    @Override
                    public void onPartialResponse(String partialResponse) {
                        ChatResponse response = JSONUtil.toBean(partialResponse, ChatResponse.class);
                        String content = response.aiMessage() != null
                                ? response.aiMessage().text()
                                : "";
                        if (content != null && !content.isEmpty()) {
                            sink.tryEmitNext(new AiChatChunk(content, null));
                        }
                    }

                    @Override
                    public void onCompleteResponse(ChatResponse completeResponse) {
                        sink.tryEmitNext(new AiChatChunk("", "STOP"));
                        sink.tryEmitComplete();
                    }

                    @Override
                    public void onError(Throwable error) {
                        sink.tryEmitError(error);
                    }
                });

        return sink.asFlux();
    }

    @Override
    public String complete(AiChatRequest request) {
        List<ChatMessage> messages = toLangChain4jMessages(request.messages());

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .build();

        ChatResponse response = chatModel.chat(chatRequest);
        AiMessage aiMessage = response.aiMessage();
        return aiMessage != null ? aiMessage.text() : "";
    }

    /**
     * 自研模型 → LangChain4j 模型
     */
    private List<ChatMessage> toLangChain4jMessages(List<AiChatMessage> messages) {
        List<ChatMessage> result = new ArrayList<>();
        for (AiChatMessage msg : messages) {
            switch (msg.role()) {
                case SYSTEM -> result.add(new SystemMessage(msg.content()));
                case USER -> result.add(new UserMessage(msg.content()));
                case ASSISTANT -> result.add(new AiMessage(msg.content()));
                case TOOL -> result.add(ToolExecutionResultMessage.from(null, msg.content()));
            }
        }
        return result;
    }
}
