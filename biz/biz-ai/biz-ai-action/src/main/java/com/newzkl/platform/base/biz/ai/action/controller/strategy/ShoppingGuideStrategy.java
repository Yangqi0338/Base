package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.biz.ai.domain.shopping.ShoppingGuideDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideReq;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

/**
 * 购物导购策略（会员）— 调 ShoppingGuideDomain，阻塞等待 Flux 完成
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
        ShoppingGuideReq req = new ShoppingGuideReq();
        req.setAccountId(accountId);
        req.setMessage(message);

        shoppingGuideDomain.chatStream(req)
                .doOnNext(chunk -> {
                    try {
                        if (chunk != null && !chunk.isEmpty()) {
                            sse.sendDelta(chunk);
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                })
                .doOnComplete(() -> {
                    try {
                        sse.sendMarkdown(sse.getAccumulated());
                        sse.sendDone();
                    } catch (Exception e) {
                        sse.sendDone();
                    }
                })
                .doOnError(e -> {
                    try {
                        sse.sendError(e.getMessage());
                        sse.sendDone();
                    } catch (Exception ignored) {
                        sse.sendDone();
                    }
                })
                .blockLast();
    }
}
