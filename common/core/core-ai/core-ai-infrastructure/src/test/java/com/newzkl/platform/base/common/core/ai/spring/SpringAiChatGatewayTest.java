package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SpringAiChatGatewayTest {

    private final ChatModel chatModel = mock(ChatModel.class);

    private final SpringAiChatGateway gateway = new SpringAiChatGateway(chatModel);

    @Test
    void searchRequestCarriesEnableSearch() {
        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.empty());

        gateway.stream(AiChatRequest.withSearch(messages())).blockLast();

        ArgumentCaptor<Prompt> captor = ArgumentCaptor.forClass(Prompt.class);
        verify(chatModel).stream(captor.capture());
        OpenAiChatOptions options = (OpenAiChatOptions) captor.getValue().getOptions();
        Map<String, Object> extraBody = options.getExtraBody();
        assertEquals(Boolean.TRUE, extraBody.get("enable_search"));
    }

    @Test
    void plainRequestKeepsNoExtraBody() {
        when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of()));

        gateway.complete(AiChatRequest.of(messages()));

        ArgumentCaptor<Prompt> captor = ArgumentCaptor.forClass(Prompt.class);
        verify(chatModel).call(captor.capture());
        assertNull(captor.getValue().getOptions());
    }

    private List<AiChatMessage> messages() {
        return List.of(new AiChatMessage(AiChatRole.USER, "查询洗面奶类目行业分析报告"));
    }
}
