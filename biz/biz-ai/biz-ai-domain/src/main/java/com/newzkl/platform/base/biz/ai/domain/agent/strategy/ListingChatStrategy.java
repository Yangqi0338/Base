package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import org.springframework.stereotype.Component;

/**
 * 上品助手策略（供应商，纯 LLM 流式对话；后续迭代接入蜂鸟生图/视频）
 *
 * @author KC
 */
@Component
public class ListingChatStrategy extends AbsLlmChatStrategy {

    /** 上品助手提示词 */
    private static final String SYSTEM_PROMPT = """
            你是供应链平台的上品助手，服务于供应商。
            你的职责：
            - 根据供应商提供的商品信息，生成商品标题、简介、卖点描述
            - 提取商品参数（规格/材质/尺寸等结构化数据）
            - 优化商品文案使其更具吸引力

            约束：
            - 生成内容符合平台规范，不夸大商品功能
            - 回复使用 markdown 格式，参数用表格展示
            - 答不出时坦诚告知

            输出格式：
            ## 商品标题
            xxx
            ## 商品简介
            xxx
            ## 核心卖点
            - 卖点1
            ## 商品参数
            | 参数 | 值 |
            |---|---|
            | 规格 | xxx |
            """;

    public ListingChatStrategy(AiChatGateway chatGateway, AiChatMemory chatMemory) {
        super(chatGateway, chatMemory);
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.LISTING;
    }

    @Override
    protected String systemPrompt() {
        return SYSTEM_PROMPT;
    }
}
