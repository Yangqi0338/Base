package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AbstractMessage;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * 内存对话记忆实现（窗口保留最近若干条，随会话失效释放）
 *
 * <p>底层用 Spring AI 的窗口记忆与内存仓库，仓库本身没有任何淘汰能力，
 * 因此会话失效时的清理由调用方驱动（会话存储的淘汰回调与清空对话入口）
 * <p>窗口外的旧消息自动丢弃，单条超长内容入仓前截断
 *
 * @author KC
 */
@Slf4j
public class InMemoryAiChatMemory implements AiChatMemory {

    /** 保留的消息条数（一问一答为 2 条） */
    private static final int MAX_MESSAGES = 20;

    /** 单条消息最大字符数（超出截断，防止长文案吃满窗口） */
    private static final int MAX_CONTENT_LENGTH = 1000;

    /** 截断标记 */
    private static final String TRUNCATED_SUFFIX = "...（内容过长已截断）";

    private final ChatMemory memory;

    public InMemoryAiChatMemory() {
        this.memory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(MAX_MESSAGES)
                .build();
    }

    @Override
    public List<AiChatMessage> history(String sessionId) {
        if (isBlank(sessionId)) {
            return List.of();
        }
        try {
            List<AiChatMessage> history = new ArrayList<>();
            for (Message message : memory.get(sessionId)) {
                AiChatMessage converted = toAiMessage(message);
                if (converted != null) {
                    history.add(converted);
                }
            }
            List<AiChatMessage> paired = fromPairedBoundary(history);
            log.debug("记忆读取: sessionId={}, 条数={}", sessionId, paired.size());
            return paired;
        } catch (Exception e) {
            log.warn("记忆读取失败（降级为无历史）: sessionId={}, {}", sessionId, e.getMessage());
            return List.of();
        }
    }

    @Override
    public void append(String sessionId, List<AiChatMessage> messages) {
        if (isBlank(sessionId) || messages == null || messages.isEmpty()) {
            return;
        }
        try {
            List<Message> springMessages = new ArrayList<>();
            for (AiChatMessage message : messages) {
                Message converted = toSpringMessage(message);
                if (converted != null) {
                    springMessages.add(converted);
                }
            }
            if (springMessages.isEmpty()) {
                return;
            }
            memory.add(sessionId, springMessages);
            log.debug("记忆写入: sessionId={}, 条数={}", sessionId, springMessages.size());
        } catch (Exception e) {
            log.warn("记忆写入失败（不影响对话）: sessionId={}, {}", sessionId, e.getMessage());
        }
    }

    @Override
    public void clear(String sessionId) {
        if (isBlank(sessionId)) {
            return;
        }
        try {
            memory.clear(sessionId);
            log.debug("记忆清空: sessionId={}", sessionId);
        } catch (Exception e) {
            log.warn("记忆清空失败: sessionId={}, {}", sessionId, e.getMessage());
        }
    }

    // ==================== 内部 ====================

    /**
     * 中转向本项目消息模型（仅保留用户与助手消息，空内容跳过）
     */
    private AiChatMessage toAiMessage(Message message) {
        if (!(message instanceof AbstractMessage abstractMessage)) {
            return null;
        }
        String text = abstractMessage.getText();
        if (text == null || text.isBlank()) {
            return null;
        }
        return switch (abstractMessage.getMessageType()) {
            case USER -> new AiChatMessage(AiChatRole.USER, text);
            case ASSISTANT -> new AiChatMessage(AiChatRole.ASSISTANT, text);
            default -> null;
        };
    }

    /**
     * 中转为 Spring AI 消息（其余角色不入记忆）
     */
    private Message toSpringMessage(AiChatMessage message) {
        String text = truncate(message.content());
        return switch (message.role()) {
            case USER -> new UserMessage(text);
            case ASSISTANT -> new AssistantMessage(text);
            default -> null;
        };
    }

    /**
     * 从成对边界起算（丢弃窗口裁剪后可能残留的孤立回答，保证首条为用户消息）
     */
    private List<AiChatMessage> fromPairedBoundary(List<AiChatMessage> messages) {
        int start = 0;
        while (start < messages.size() && messages.get(start).role() != AiChatRole.USER) {
            start++;
        }
        return start == 0 ? messages : new ArrayList<>(messages.subList(start, messages.size()));
    }

    /**
     * 单条内容截断
     */
    private String truncate(String content) {
        if (content == null) {
            return "";
        }
        return content.length() > MAX_CONTENT_LENGTH
                ? content.substring(0, MAX_CONTENT_LENGTH) + TRUNCATED_SUFFIX
                : content;
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}