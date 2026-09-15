package com.newzkl.platform.base.common.core.ai.model;

import java.util.List;

/**
 * AI 对话请求
 *
 * @param messages 消息列表（system + user + assistant 交替）
 * @param model    模型名（可选，为空时用默认模型）
 * @param tools    工具 schema 列表（可选，Function Calling 用）
 * @author KC
 */
public record AiChatRequest(
        List<AiChatMessage> messages,
        String model,
        List<AiToolSpec> tools
) {
    /**
     * 无工具的简单请求
     */
    public static AiChatRequest of(List<AiChatMessage> messages) {
        return new AiChatRequest(messages, null, null);
    }

    /**
     * 带工具的请求
     */
    public static AiChatRequest withTools(List<AiChatMessage> messages, List<AiToolSpec> tools) {
        return new AiChatRequest(messages, null, tools);
    }
}
