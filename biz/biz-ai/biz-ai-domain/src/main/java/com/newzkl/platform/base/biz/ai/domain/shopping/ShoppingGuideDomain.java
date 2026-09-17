package com.newzkl.platform.base.biz.ai.domain.shopping;

import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideReq;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideRes;
import reactor.core.publisher.Flux;

/**
 * 购物导购 Domain（Embedding 用户意图 + 检索商品 + LLM 推荐）
 *
 * @author KC
 */
public interface ShoppingGuideDomain {

    /**
     * 流式对话（SSE 场景）
     */
    Flux<String> chatStream(ShoppingGuideReq req);

    /**
     * 非流式对话
     */
    ShoppingGuideRes chat(ShoppingGuideReq req);
}
