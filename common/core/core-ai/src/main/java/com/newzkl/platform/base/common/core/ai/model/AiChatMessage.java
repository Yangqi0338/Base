package com.newzkl.platform.base.common.core.ai.model;

/**
 * AI 对话消息
 *
 * @param role    角色
 * @param content 消息内容
 * @author KC
 */
public record AiChatMessage(
        AiChatRole role,
        String content
) {
}
