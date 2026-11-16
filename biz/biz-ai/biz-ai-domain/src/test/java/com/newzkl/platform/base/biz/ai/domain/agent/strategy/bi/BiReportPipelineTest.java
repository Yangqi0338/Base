package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BiReportPipelineTest {

    private static final String MESSAGE = "查询洗面奶类目90天行业分析报告，输出市场规模、价格带分布、TOP10热销商品、用户正负向评价、热门短视频卖点。";

    private final AiChatGateway gateway = mock(AiChatGateway.class);

    private final BiReportPipeline pipeline = new BiReportPipeline(gateway);

    @Test
    void forwardsModelChunksAndStops() {
        when(gateway.stream(any(AiChatRequest.class))).thenReturn(Flux.just(
                new AiChatChunk("## 市场规模\n", null),
                new AiChatChunk("约 200 亿元", null)));

        List<AiChatChunk> chunks = pipeline.answer(req()).collectList().block();

        assertEquals(3, chunks.size());
        assertEquals("## 市场规模\n", chunks.get(0).content());
        assertEquals("约 200 亿元", chunks.get(1).content());
        assertEquals("STOP", chunks.get(2).finishReason());
    }

    @Test
    void requestCarriesSearchFlagAndPrompt() {
        when(gateway.stream(any(AiChatRequest.class))).thenReturn(Flux.just(new AiChatChunk("报告内容", null)));

        pipeline.answer(req()).collectList().block();

        ArgumentCaptor<AiChatRequest> captor = ArgumentCaptor.forClass(AiChatRequest.class);
        verify(gateway).stream(captor.capture());
        AiChatRequest request = captor.getValue();
        assertTrue(request.enableSearch());
        assertEquals(AiChatRole.SYSTEM, request.messages().get(0).role());
        assertFalse(request.messages().get(0).content().isBlank());
        assertEquals(AiChatRole.USER, request.messages().get(1).role());
        assertEquals(MESSAGE, request.messages().get(1).content());
    }

    @Test
    void forwardsThinkingSeparatelyFromReportContent() {
        when(gateway.stream(any(AiChatRequest.class))).thenReturn(Flux.just(
                new AiChatChunk("", null, null, null, "先分析类目与价格带"),
                new AiChatChunk("## 市场规模\n", null)));

        List<AiChatChunk> chunks = pipeline.answer(req()).collectList().block();

        assertEquals(3, chunks.size());
        assertEquals("先分析类目与价格带", chunks.get(0).thinking());
        assertEquals("", chunks.get(0).content());
        assertEquals("## 市场规模\n", chunks.get(1).content());
        assertNull(chunks.get(1).thinking());
        assertEquals("STOP", chunks.get(2).finishReason());
    }

    @Test
    void thinkingOnlyStillFallsBackToReadableReply() {
        when(gateway.stream(any(AiChatRequest.class))).thenReturn(Flux.just(
                new AiChatChunk("", null, null, null, "只有思考没有正文")));

        List<AiChatChunk> chunks = pipeline.answer(req()).collectList().block();

        AiChatChunk last = chunks.get(chunks.size() - 1);
        assertEquals("STOP", last.finishReason());
        assertEquals(BiReportPrompts.REPORT_FAIL_REPLY, last.content());
    }

    @Test
    void blankOutputFallsBackToReadableReply() {
        when(gateway.stream(any(AiChatRequest.class))).thenReturn(Flux.just(new AiChatChunk("", null)));

        List<AiChatChunk> chunks = pipeline.answer(req()).collectList().block();

        AiChatChunk last = chunks.get(chunks.size() - 1);
        assertEquals("STOP", last.finishReason());
        assertEquals(BiReportPrompts.REPORT_FAIL_REPLY, last.content());
    }

    private AiAgentChatReq req() {
        return new AiAgentChatReq(AiEnum.AgentType.BI_ASSISTANT, MESSAGE, "session-1", 1L, null, null);
    }
}
