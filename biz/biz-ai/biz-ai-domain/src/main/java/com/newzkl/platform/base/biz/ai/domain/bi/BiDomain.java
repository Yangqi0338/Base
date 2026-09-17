package com.newzkl.platform.base.biz.ai.domain.bi;

import com.newzkl.platform.base.biz.ai.model.bi.BiChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatRes;
import reactor.core.publisher.Flux;

/**
 * BI 助理 Domain（按身份加载提示词 + SQL 生成 + 白名单校验 + 执行 + 解读）
 *
 * @author KC
 */
public interface BiDomain {

    /**
     * 流式对话（SSE 场景）
     */
    Flux<String> chatStream(BiChatReq req);

    /**
     * 非流式对话（内部调用）
     */
    BiChatRes chat(BiChatReq req);
}
