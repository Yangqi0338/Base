package com.newzkl.platform.base.biz.ai.domain.selection;

import com.newzkl.platform.base.biz.ai.model.selection.SelectionChatReq;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionChatRes;
import reactor.core.publisher.Flux;

/**
 * 选品助手 Domain（Agent 多轮对话 + 向量检索）
 *
 * @author KC
 */
public interface SelectionDomain {

    /**
     * 流式对话（SSE 场景）
     */
    Flux<String> chatStream(SelectionChatReq req);

    /**
     * 非流式对话
     */
    SelectionChatRes chat(SelectionChatReq req);
}