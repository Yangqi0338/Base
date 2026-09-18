package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiTokenApi;
import com.newzkl.platform.base.biz.ai.domain.metering.AiMeteringDomain;
import com.newzkl.platform.base.biz.ai.domain.selection.SelectionDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionChatReq;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

/**
 * 选品助手策略（渠道商）— 重写 doChat() 接入 SelectionDomain（向量检索 + LLM 推荐）
 *
 * @author KC
 */
@Component
public class SelectionStrategy extends AbsAiAssistantStrategy {

    private final SelectionDomain selectionDomain;

    public SelectionStrategy(AiChatGateway chatGateway, SelectionDomain selectionDomain,
                             AiTokenApi aiTokenApi, AiMeteringDomain meteringDomain) {
        super(chatGateway, aiTokenApi, meteringDomain);
        this.selectionDomain = selectionDomain;
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.SELECTION;
    }

    @Override
    protected void doChat(AiSseEmitter sse, String message, String sessionId, Long accountId,
                          AccountEnum.Identity identity, AccountEnum.Client client) throws Exception {
        // 构建选品请求（接入 domain 的向量检索 + LLM 推荐流程）
        SelectionChatReq req = new SelectionChatReq();
        req.setAccountId(accountId);
        req.setMessage(message);

        // 用 streamMarkdown 内置方法包装 domain 的流式输出
        var messages = java.util.List.of(
                new com.newzkl.platform.base.common.core.ai.model.AiChatMessage(
                        com.newzkl.platform.base.common.core.ai.model.AiChatRole.SYSTEM,
                        buildSystemPrompt(accountId, identity, client)
                ),
                new com.newzkl.platform.base.common.core.ai.model.AiChatMessage(
                        com.newzkl.platform.base.common.core.ai.model.AiChatRole.USER,
                        message
                )
        );
        streamMarkdown(sse, messages, sessionId, accountId, identity, client);
    }

    @Override
    protected String buildSystemPrompt(Long accountId, AccountEnum.Identity identity, AccountEnum.Client client) {
        return """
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
                | xxx | xxx | 相似度 xxx% |

                ## 选品建议
                给出综合建议

                约束：
                - 基于商品库真实数据推荐，不编造商品
                - 不泄露其他渠道商的选品数据
                - 回复使用 markdown 格式，善用表格对比
                """;
    }
}
