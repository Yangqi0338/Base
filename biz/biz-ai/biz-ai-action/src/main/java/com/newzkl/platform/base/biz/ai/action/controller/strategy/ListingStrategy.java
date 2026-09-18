package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiTokenApi;
import com.newzkl.platform.base.biz.ai.domain.fengniao.FengniaoGateway;
import com.newzkl.platform.base.biz.ai.domain.metering.AiMeteringDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

/**
 * 上品助手策略（供应商）— 继承 AbsAiAssistantStrategy + 预留 FengniaoGateway
 *
 * @author KC
 */
@Component
public class ListingStrategy extends AbsAiAssistantStrategy {

    private final FengniaoGateway fengniaoGateway;

    public ListingStrategy(AiChatGateway chatGateway, FengniaoGateway fengniaoGateway,
                           AiTokenApi aiTokenApi, AiMeteringDomain meteringDomain) {
        super(chatGateway, aiTokenApi, meteringDomain);
        this.fengniaoGateway = fengniaoGateway;
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.LISTING;
    }

    @Override
    protected String buildSystemPrompt(Long accountId, AccountEnum.Identity identity, AccountEnum.Client client) {
        return """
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
    }

    // TODO: 后续重写 doChat()，接入 FengniaoGateway 生图/视频
    // 当前版本走 LLM 文案生成，生图/视频在后续迭代
}
