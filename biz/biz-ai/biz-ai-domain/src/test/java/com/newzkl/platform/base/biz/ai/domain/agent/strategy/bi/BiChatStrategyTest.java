package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BiChatStrategyTest {

    private final BiQueryPipeline queryPipeline = mock(BiQueryPipeline.class);

    private final BiReportPipeline reportPipeline = mock(BiReportPipeline.class);

    private final BiChatStrategy strategy = new BiChatStrategy(queryPipeline, reportPipeline, new BiIntentAnalyzer());

    @Test
    void reportQuestionFromSupplierGoesToReportPipeline() {
        when(reportPipeline.answer(any(AiAgentChatReq.class)))
                .thenReturn(Flux.just(new AiChatChunk("报告内容", "STOP")));
        AiAgentChatReq req = req(AccountEnum.Client.SUPPLIER, "查询洗面奶类目90天行业分析报告");

        List<AiChatChunk> chunks = strategy.chatStream(req).collectList().block();

        assertEquals("报告内容", chunks.get(0).content());
        verify(reportPipeline).answer(req);
        verify(queryPipeline, never()).answer(any());
    }

    @Test
    void dataQuestionFromSupplierGoesToQueryPipeline() {
        when(queryPipeline.answer(any(AiAgentChatReq.class)))
                .thenReturn(Flux.just(new AiChatChunk("数据结果", "STOP")));
        AiAgentChatReq req = req(AccountEnum.Client.SUPPLIER, "近30天销量分析报告");

        List<AiChatChunk> chunks = strategy.chatStream(req).collectList().block();

        assertEquals("数据结果", chunks.get(0).content());
        verify(queryPipeline).answer(req);
        verify(reportPipeline, never()).answer(any());
    }

    @Test
    void reportQuestionFromOtherClientGoesToQueryPipeline() {
        when(queryPipeline.answer(any(AiAgentChatReq.class)))
                .thenReturn(Flux.just(new AiChatChunk("数据结果", "STOP")));
        AiAgentChatReq req = req(AccountEnum.Client.ADMIN, "查询洗面奶类目90天行业分析报告");

        strategy.chatStream(req).collectList().block();

        verify(queryPipeline).answer(req);
        verify(reportPipeline, never()).answer(any());
    }

    private AiAgentChatReq req(AccountEnum.Client client, String message) {
        return new AiAgentChatReq(AiEnum.AgentType.BI_ASSISTANT, message, "session-1", 1L, null, client);
    }
}
