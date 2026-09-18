package com.newzkl.platform.base.biz.ai.domain.shopping;

import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideReq;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideRes;

import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import reactor.core.publisher.Flux;

/**
 * 购物导购 Domain（Embedding 用户意图 + 检索商品 + LLM 推荐）
 *
 * @author KC
 */
public interface ShoppingGuideDomain {

    /**
     * 流式对话（SSE 场景；返回原始 chunk 以保留 usage 计量信息）
     */
    Flux<AiChatChunk> chatStream(ShoppingGuideReq req);

    /**
     * 非流式对话
     */
    ShoppingGuideRes chat(ShoppingGuideReq req);
}
