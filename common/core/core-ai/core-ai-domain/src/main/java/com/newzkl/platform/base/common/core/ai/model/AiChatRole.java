package com.newzkl.platform.base.common.core.ai.model;

/**
 * AI 对话消息角色
 *
 * @author KC
 */
public enum AiChatRole {

    /** 系统提示词 */
    SYSTEM,

    /** 用户消息 */
    USER,

    /** AI 回复 */
    ASSISTANT,

    /** 工具调用结果 */
    TOOL
}
