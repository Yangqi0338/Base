package com.newzkl.platform.base.common.core.ai.model;

import java.util.List;

/**
 * AI 对话请求
 *
 * @param messages     消息列表（system + user + assistant 交替）
 * @param model        模型名（可选，为空时用默认模型）
 * @param tools        工具 schema 列表（可选，Function Calling 用）
 * @param imageUrls    图片 URL 列表（可选，多模态对话用，仅附在最后一条用户消息上）
 * @param enableSearch 是否开启联网搜索（模型服务支持时生效）
 * @author KC
 */
public record AiChatRequest(
        List<AiChatMessage> messages,
        String model,
        List<AiToolSpec> tools,
        List<String> imageUrls,
        boolean enableSearch
) {
    /**
     * 纯文本请求（兼容未携带图片的调用）
     */
    public AiChatRequest(List<AiChatMessage> messages, String model, List<AiToolSpec> tools) {
        this(messages, model, tools, List.of(), false);
    }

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

    /**
     * 带图片的多模态请求（模型为空时用默认模型）
     */
    public static AiChatRequest withImages(List<AiChatMessage> messages, List<String> imageUrls) {
        return new AiChatRequest(messages, null, null,
                imageUrls == null ? List.of() : List.copyOf(imageUrls), false);
    }

    /**
     * 开启联网搜索的纯文本请求
     *
     * @param messages 消息列表
     * @return 联网搜索请求
     */
    public static AiChatRequest withSearch(List<AiChatMessage> messages) {
        return new AiChatRequest(messages, null, null, List.of(), true);
    }
}
