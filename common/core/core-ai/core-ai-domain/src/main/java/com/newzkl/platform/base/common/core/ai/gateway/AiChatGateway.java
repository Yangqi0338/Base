package com.newzkl.platform.base.common.core.ai.gateway;

import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import reactor.core.publisher.Flux;

/**
 * AI 对话网关 SPI（biz 层只依赖此接口，不 import LangChain4j）
 *
 * @author KC
 */
public interface AiChatGateway {

    /**
     * 流式对话（返回 token 增量流）
     *
     * @param request 对话请求
     * @return 增量文本流，finishReason=STOP 时结束
     */
    Flux<AiChatChunk> stream(AiChatRequest request);

    /**
     * 非流式对话（查询器 / 内部调用用）
     *
     * @param request 对话请求
     * @return 单帧结果，content 为完整回复文本，usage 为本次调用的 token 用量
     */
    AiChatChunk complete(AiChatRequest request);
}
