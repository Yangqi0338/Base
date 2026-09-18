package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiTokenApi;
import com.newzkl.platform.base.biz.ai.domain.metering.AiMeteringDomain;
import com.newzkl.platform.base.biz.ai.domain.shopping.ShoppingGuideDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideReq;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiTokenUsage;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

/**
 * 购物导购策略（会员）— 重写 doChat() 接入 ShoppingGuideDomain
 *
 * <p>ShoppingGuideDomain 内部已包含完整流程：
 * 1. 文本 Embedding → 存入 user_think_posts（用户意图库）
 * 2. 多模态 Embedding → 从 spu_posts 检索匹配商品
 * 3. 注入检索结果到 system prompt → LLM 推荐
 * 4. 返回流式 markdown</p>
 *
 * <p>domain 返回原始 {@link com.newzkl.platform.base.common.core.ai.model.AiChatChunk}
 * 以保留 usage 计量信息（STOP chunk 携带）。</p>
 *
 * @author KC
 */
@Component
public class ShoppingGuideStrategy extends AbsAiAssistantStrategy {

    private final ShoppingGuideDomain shoppingGuideDomain;

    public ShoppingGuideStrategy(AiChatGateway chatGateway, ShoppingGuideDomain shoppingGuideDomain,
                                 AiTokenApi aiTokenApi, AiMeteringDomain meteringDomain) {
        super(chatGateway, aiTokenApi, meteringDomain);
        this.shoppingGuideDomain = shoppingGuideDomain;
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.SHOPPING_GUIDE;
    }

    @Override
    protected void doChat(AiSseEmitter sse, String message, String sessionId, Long accountId,
                          AccountEnum.Identity identity, AccountEnum.Client client) throws Exception {
        ShoppingGuideReq req = new ShoppingGuideReq();
        req.setAccountId(accountId);
        req.setMessage(message);

        long start = System.currentTimeMillis();
        AtomicReference<AiTokenUsage> usageRef = new AtomicReference<>();

        // 调 ShoppingGuideDomain 完整流程（Embedding 存意图 + 向量检索 + LLM 流式）
        shoppingGuideDomain.chatStream(req)
                .doOnNext(chunk -> {
                    try {
                        if (chunk.usage() != null) {
                            usageRef.set(chunk.usage());
                        }
                        String content = chunk.content() != null ? chunk.content() : "";
                        if (!content.isEmpty()) {
                            sse.sendDelta(content);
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
                    meter(sessionId, accountId, identity, client, usageRef.get(),
                            System.currentTimeMillis() - start, true, null);
                })
                .doOnError(e -> {
                    try {
                        sse.sendError(e.getMessage());
                        sse.sendDone();
                    } catch (Exception ignored) {
                        sse.sendDone();
                    }
                    meter(sessionId, accountId, identity, client, usageRef.get(),
                            System.currentTimeMillis() - start, false, e.getMessage());
                })
                .subscribe();
    }
}
