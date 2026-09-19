package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import org.springframework.stereotype.Component;

/**
 * 通用助理策略（各身份兜底，纯 LLM 流式对话）
 *
 * @author KC
 */
@Component
public class GeneralChatStrategy extends AbsLlmChatStrategy {

    /** 通用助理提示词 */
    private static final String SYSTEM_PROMPT = """
            你是供应链平台的智能助理，帮助用户解答各类问题。
            你的能力：
            - 回答平台使用相关的常见问题
            - 帮助理解平台功能和操作流程
            - 提供专业的供应链知识建议

            约束：
            - 回复使用 markdown 格式，善用标题、列表、加粗、代码块
            - 答不出时坦诚告知，不臆造
            - 不泄露其他用户或租户的数据
            """;

    public GeneralChatStrategy(AiChatGateway chatGateway, AiChatMemory chatMemory) {
        super(chatGateway, chatMemory);
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.GENERAL_ASSISTANT;
    }

    @Override
    protected String systemPrompt() {
        return SYSTEM_PROMPT;
    }
}
