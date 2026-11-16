package com.newzkl.platform.base.common.core.ai.model;

import java.util.List;
import java.util.Map;

/**
 * AI 流式响应增量
 *
 * @param content      本次增量文本
 * @param finishReason 结束原因（null = 还在生成，STOP = 正常结束）
 * @param usage        token 用量（仅 STOP chunk 携带，中途 chunk 为 null）
 * @param products     结构化商品卡片（仅选品检索轮携带，其余 Agent 为 null 不下发）
 * @param thinking     思考内容增量（仅行业分析报告链路携带，其余 Agent 为 null 不下发）
 * @author KC
 */
public record AiChatChunk(
        String content,
        String finishReason,
        AiTokenUsage usage,
        List<Map<String, Object>> products,
        String thinking
) {
    /**
     * 无用量信息与侧信道数据的增量（兼容旧调用）
     */
    public AiChatChunk(String content, String finishReason) {
        this(content, finishReason, null, null, null);
    }

    /**
     * 无侧信道数据的增量
     */
    public AiChatChunk(String content, String finishReason, AiTokenUsage usage) {
        this(content, finishReason, usage, null, null);
    }

    /**
     * 无思考内容的增量
     */
    public AiChatChunk(String content, String finishReason, AiTokenUsage usage, List<Map<String, Object>> products) {
        this(content, finishReason, usage, products, null);
    }
}
