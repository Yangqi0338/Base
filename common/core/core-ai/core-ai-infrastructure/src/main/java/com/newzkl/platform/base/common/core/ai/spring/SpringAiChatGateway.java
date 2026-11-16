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
import org.springframework.ai.content.Media;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.util.MimeType;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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

    /**
     * 百炼联网搜索参数名（OpenAI 兼容端点透传至请求体）
     */
    private static final String ENABLE_SEARCH = "enable_search";

    /**
     * 百炼联网搜索策略参数名
     */
    private static final String SEARCH_OPTIONS = "search_options";

    /**
     * 强制联网搜索参数名（跳过模型意图判定，避免判定不联网导致搜索不触发）
     */
    private static final String FORCED_SEARCH = "forced_search";

    /**
     * Spring AI 思考内容元数据 key（OpenAI 兼容 reasoning_content 的映射）
     */
    private static final String REASONING_CONTENT = "reasoningContent";

    private final ChatModel chatModel;

    public SpringAiChatGateway(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @Override
    public Flux<AiChatChunk> stream(AiChatRequest request) {
        Prompt prompt = toPrompt(request);
        AtomicReference<AiTokenUsage> usageRef = new AtomicReference<>();

        return chatModel.stream(prompt)
                .map(response -> {
                    AiTokenUsage usage = extractUsage(response);
                    if (usage != null) {
                        usageRef.set(usage);
                    }
                    return new AiChatChunk(extractContent(response), null, null, null, extractReasoning(response));
                })
                // 末帧需惰性构造：用量在流结束后才就绪，提前构造会取到空值
                .concatWith(Mono.fromSupplier(() -> new AiChatChunk("", "STOP", usageRef.get())));
    }

    @Override
    public AiChatChunk complete(AiChatRequest request) {
        Prompt prompt = toPrompt(request);
        ChatResponse response = chatModel.call(prompt);
        return new AiChatChunk(extractContent(response), "STOP", extractUsage(response));
    }

    /**
     * 构造模型调用提示词（开启联网搜索时强制联网，未开启保持默认装配参数）
     */
    private Prompt toPrompt(AiChatRequest request) {
        List<Message> messages = toSpringAiMessages(request);
        if (!request.enableSearch()) {
            return new Prompt(messages);
        }
        return new Prompt(messages, OpenAiChatOptions.builder()
                .extraBody(Map.of(ENABLE_SEARCH, true, SEARCH_OPTIONS, Map.of(FORCED_SEARCH, true)))
                .build());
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

    /**
     * 提取本次响应的思考内容（无思考信息返回 null）
     */
    private String extractReasoning(ChatResponse response) {
        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            return null;
        }
        Object reasoning = response.getResult().getOutput().getMetadata().get(REASONING_CONTENT);
        return reasoning instanceof String text && !text.isEmpty() ? text : null;
    }

    /**
     * 转换消息列表；图片仅挂到最后一条用户消息上，其余消息保持纯文本
     */
    private List<Message> toSpringAiMessages(AiChatRequest request) {
        List<AiChatMessage> rawMessages = request.messages();
        List<String> imageUrls = request.imageUrls() == null ? List.of() : request.imageUrls();
        int lastUserIndex = lastUserIndex(rawMessages);
        List<Message> result = new ArrayList<>(rawMessages.size());
        for (int i = 0; i < rawMessages.size(); i++) {
            AiChatMessage msg = rawMessages.get(i);
            switch (msg.role()) {
                case SYSTEM -> result.add(new SystemMessage(msg.content()));
                case USER -> result.add(userMessage(msg.content(), i == lastUserIndex ? imageUrls : List.of()));
                case ASSISTANT, TOOL -> result.add(new AssistantMessage(msg.content()));
            }
        }
        return result;
    }

    /**
     * 构造用户消息（无图片时退化为纯文本消息）
     */
    private Message userMessage(String text, List<String> imageUrls) {
        if (imageUrls.isEmpty()) {
            return new UserMessage(text);
        }
        return UserMessage.builder().text(text).media(toMedias(imageUrls)).build();
    }

    /**
     * 图片 URL → Spring AI 媒体对象（按 URL 后缀推断 MIME，无法识别时按 JPEG）
     */
    private List<Media> toMedias(List<String> imageUrls) {
        List<Media> medias = new ArrayList<>(imageUrls.size());
        for (String imageUrl : imageUrls) {
            medias.add(new Media(mimeTypeOf(imageUrl), URI.create(imageUrl)));
        }
        return medias;
    }

    /**
     * 按图片 URL 后缀推断 MIME 类型
     */
    private MimeType mimeTypeOf(String imageUrl) {
        String path = URI.create(imageUrl).getPath();
        String lower = path == null ? "" : path.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return Media.Format.IMAGE_PNG;
        }
        if (lower.endsWith(".webp")) {
            return Media.Format.IMAGE_WEBP;
        }
        if (lower.endsWith(".gif")) {
            return Media.Format.IMAGE_GIF;
        }
        return Media.Format.IMAGE_JPEG;
    }

    /**
     * 最后一条用户消息的下标（无用户消息返回 -1）
     */
    private int lastUserIndex(List<AiChatMessage> messages) {
        int lastUserIndex = -1;
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).role() == AiChatRole.USER) {
                lastUserIndex = i;
            }
        }
        return lastUserIndex;
    }
}
