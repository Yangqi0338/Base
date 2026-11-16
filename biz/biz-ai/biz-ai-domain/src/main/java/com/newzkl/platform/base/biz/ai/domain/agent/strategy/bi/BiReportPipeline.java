package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 行业分析报告管线
 *
 * <p>开启联网搜索后由大模型生成行业分析报告，增量下发；模型未产出内容时以可读话术收口</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BiReportPipeline {

    private final AiChatGateway chatGateway;

    /**
     * 生成行业分析报告
     *
     * <p>用户问题原样透传，类目与时间范围由模型解析；用量随各帧带出供上层计量</p>
     *
     * @param req 对话请求
     * @return 报告增量，末帧结束
     */
    public Flux<AiChatChunk> answer(AiAgentChatReq req) {
        return Flux.defer(() -> generate(req));
    }

    private Flux<AiChatChunk> generate(AiAgentChatReq req) {
        AiChatRequest request = AiChatRequest.withSearch(List.of(
                new AiChatMessage(AiChatRole.SYSTEM, BiReportPrompts.REPORT_SYSTEM_PROMPT),
                new AiChatMessage(AiChatRole.USER, req.getMessage())));
        StringBuilder report = new StringBuilder();
        return Flux.defer(() -> chatGateway.stream(request))
                .map(chunk -> new AiChatChunk(chunk.content(), null, chunk.usage(), null, chunk.thinking()))
                .doOnNext(chunk -> {
                    if (chunk.content() != null) {
                        report.append(chunk.content());
                    }
                })
                .concatWith(Flux.defer(() -> {
                    // 模型未产出内容时给可读话术，避免用户收到空白回答
                    String ending = "";
                    if (report.toString().isBlank()) {
                        log.warn("行业分析报告生成为空: sessionId={}", req.getSessionId());
                        ending = BiReportPrompts.REPORT_FAIL_REPLY;
                    }
                    return Flux.just(new AiChatChunk(ending, "STOP"));
                }));
    }
}
