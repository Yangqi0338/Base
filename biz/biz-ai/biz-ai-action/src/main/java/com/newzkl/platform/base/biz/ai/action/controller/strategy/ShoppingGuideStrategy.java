package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.biz.ai.domain.shopping.ShoppingGuideDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideReq;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 购物导购策略（会员）— 重写 doChat() 接入 ShoppingGuideDomain（Embedding 用户意图 + 向量检索商品 + LLM 推荐）
 *
 * @author KC
 */
@Component
public class ShoppingGuideStrategy extends AbsAiAssistantStrategy {

    private final ShoppingGuideDomain shoppingGuideDomain;

    public ShoppingGuideStrategy(AiChatGateway chatGateway, ShoppingGuideDomain shoppingGuideDomain) {
        super(chatGateway);
        this.shoppingGuideDomain = shoppingGuideDomain;
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.SHOPPING_GUIDE;
    }

    @Override
    protected void doChat(AiSseEmitter sse, String message, Long accountId,
                          AccountEnum.Identity identity, AccountEnum.Client client) throws Exception {
        // 构建购物导购请求（接入 domain 的 Embedding 存储 + 向量检索 + LLM 推荐）
        ShoppingGuideReq req = new ShoppingGuideReq();
        req.setAccountId(accountId);
        req.setMessage(message);

        // 用 streamMarkdown 内置方法包装 domain 的流式输出
        var messages = List.of(
                new AiChatMessage(AiChatRole.SYSTEM, buildSystemPrompt(accountId, identity, client)),
                new AiChatMessage(AiChatRole.USER, message)
        );
        streamMarkdown(sse, messages);
    }

    @Override
    protected String buildSystemPrompt(Long accountId, AccountEnum.Identity identity, AccountEnum.Client client) {
        return """
                你是供应链平台的购物导购助手，服务于普通会员消费者。
                你的能力：
                - 理解会员的购物需求（品类、价格、用途、风格）
                - 从商品库中检索匹配的商品（优先推荐相关度高的）
                - 综合推荐并引导下单

                回复格式：
                ## 需求理解
                先简要理解用户需求

                ## 推荐商品
                | 商品 | 分类 | 推荐理由 | 相似度 |
                |---|---|---|---|
                | xxx | xxx | xxx | xxx% |

                ## 购买建议
                给出综合建议

                约束：
                - 只推荐平台在售商品，不编造商品
                - 不泄露供应商/渠道商的内部价格体系
                - 回复使用 markdown 格式，善用列表、加粗
                - 答不出时坦诚告知
                """;
    }
}
