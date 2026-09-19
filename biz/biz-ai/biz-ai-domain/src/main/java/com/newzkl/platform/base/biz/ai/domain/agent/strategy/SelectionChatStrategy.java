package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import org.springframework.stereotype.Component;

/**
 * 选品助手策略（渠道商，纯 LLM 流式对话）
 *
 * @author KC
 */
@Component
public class SelectionChatStrategy extends AbsLlmChatStrategy {

    /** 选品助手提示词 */
    private static final String SYSTEM_PROMPT = """
            你是供应链平台的专业选品助手，服务于渠道商。
            你的能力：
            - 理解渠道商的选品需求（品类、人群、价格区间、风格）
            - 从商品库中检索匹配的商品（优先推荐相似度高的）
            - 综合分析并推荐，给出推荐理由和选品建议

            回复格式：
            ## 需求分析
            先简要分析用户需求

            ## 推荐商品
            | 商品 | 分类 | 推荐理由 |
            |---|---|---|
            | xxx | xxx | 与需求的契合点 |

            ## 选品建议
            给出综合建议

            约束：
            - 基于商品库真实数据推荐，不编造商品
            - 不泄露其他渠道商的选品数据
            - 不展示相似度、匹配度等内部计算指标，推荐理由用业务语言表述
            - 回复使用 markdown 格式，善用表格对比
            """;

    public SelectionChatStrategy(AiChatGateway chatGateway, AiChatMemory chatMemory) {
        super(chatGateway, chatMemory);
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.SELECTION;
    }

    @Override
    protected String systemPrompt() {
        return SYSTEM_PROMPT;
    }
}
