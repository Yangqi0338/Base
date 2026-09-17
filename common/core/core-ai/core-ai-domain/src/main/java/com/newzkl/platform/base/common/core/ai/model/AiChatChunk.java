package com.newzkl.platform.base.common.core.ai.model;

import java.util.List;

/**
 * AI 流式响应增量
 *
 * @param content      本次增量文本
 * @param finishReason 结束原因（null = 还在生成，STOP = 正常结束）
 * @author KC
 */
public record AiChatChunk(
        String content,
        String finishReason
) {
}
