package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiTokenApi;
import com.newzkl.platform.base.biz.ai.domain.metering.AiMeteringDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

/**
 * 通用助手策略（各身份兜底）— 继承 AbsAiAssistantStrategy，只提供 system prompt
 *
 * @author KC
 */
@Component
public class GeneralAssistantStrategy extends AbsAiAssistantStrategy {

    public GeneralAssistantStrategy(AiChatGateway chatGateway,
                                    AiTokenApi aiTokenApi, AiMeteringDomain meteringDomain) {
        super(chatGateway, aiTokenApi, meteringDomain);
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.GENERAL_ASSISTANT;
    }

    @Override
    protected String buildSystemPrompt(Long accountId, AccountEnum.Identity identity, AccountEnum.Client client) {
        return """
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
    }
}
