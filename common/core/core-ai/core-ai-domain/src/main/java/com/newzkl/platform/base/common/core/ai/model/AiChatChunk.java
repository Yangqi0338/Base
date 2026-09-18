package com.newzkl.platform.base.common.core.ai.model;

/**
 * AI 流式响应增量
 *
 * @param content      本次增量文本
 * @param finishReason 结束原因（null = 还在生成，STOP = 正常结束）
 * @param usage        token 用量（仅 STOP chunk 携带，中途 chunk 为 null）
 * @author KC
 */
public record AiChatChunk(
        String content,
        String finishReason,
        AiTokenUsage usage
) {
    /**
     * 无用量信息的增量（兼容旧调用）
     */
    public AiChatChunk(String content, String finishReason) {
        this(content, finishReason, null);
    }
}
