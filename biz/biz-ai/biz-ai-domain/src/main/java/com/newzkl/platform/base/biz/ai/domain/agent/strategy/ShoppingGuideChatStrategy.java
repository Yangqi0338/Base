package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.domain.shopping.ShoppingGuideDomain;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideReq;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * 购物导购策略（会员消费者，Embedding 用户意图 + 向量检索商品 + LLM 推荐）
 *
 * <p>透传 {@link ShoppingGuideDomain} 的原始增量流，
 * STOP chunk 携带 usage 供计量</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class ShoppingGuideChatStrategy implements AiAgentChatStrategy {

    private final ShoppingGuideDomain shoppingGuideDomain;

    @Override
    public AiAgentType agentType() {
        return AiAgentType.SHOPPING_GUIDE;
    }

    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        ShoppingGuideReq guideReq = new ShoppingGuideReq();
        guideReq.setAccountId(req.accountId());
        guideReq.setMessage(req.message());
        return shoppingGuideDomain.chatStream(guideReq);
    }
}
