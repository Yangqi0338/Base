package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.domain.adapt.spi.BiDataProvider;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiTokenUsage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/**
 * BI 查询管线（元数据 → 组装查询 → 校验 → 执行 → 解读 → 渲染）
 *
 * <p>数据来源为可选装配扩展点，未装配时直接返回不可用话术</p>
 * <p>容错口径：数据表为空、校验不过、查询异常、结果为空均短路返回可读话术，
 * 不进入解读环节，也不暴露实现细节</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BiQueryPipeline {

    /**
     * 数据来源未装配话术
     */
    private static final String DATA_UNAVAILABLE_REPLY = "抱歉，数据查询服务暂时不可用，请稍后再试";

    /**
     * 无可查数据话术
     */
    private static final String NO_DATA_REPLY = "你当前还没有可查询的经营数据";

    /**
     * 校验不过话术
     */
    private static final String REJECT_REPLY = "这个问题我暂时回答不了，换个说法或调整一下范围再试试";

    /**
     * 查询失败话术
     */
    private static final String QUERY_FAIL_REPLY = "抱歉，暂时无法获取该数据，请稍后重试";

    /**
     * 查询空结果话术
     */
    private static final String EMPTY_RESULT_REPLY = "暂无相关数据，可以换个时间范围或条件再问我";

    private final AiChatGateway chatGateway;
    private final BiPromptBuilder promptBuilder;
    private final BiQueryValidator queryValidator;
    private final BiResultRenderer resultRenderer;

    /**
     * BI 数据来源扩展点（plugin-bi 侧实现，可选装配）
     */
    private final ObjectProvider<BiDataProvider> dataProviderProvider;

    /**
     * 回答经营数据提问
     *
     * <p>查询完整解析与执行后增量生成解读，最后追加业务表格，两轮用量分别带出</p>
     *
     * @param req 对话请求
     * @return 面向业务用户的回答增量，短路分支直接返回可读话术
     */
    public Flux<AiChatChunk> answer(AiAgentChatReq req) {
        return Flux.defer(() -> prepareAnswer(req));
    }

    private Flux<AiChatChunk> prepareAnswer(AiAgentChatReq req) {
        BiDataProvider dataProvider = dataProviderProvider.getIfAvailable();
        if (dataProvider == null) {
            log.error("BI 数据源未装配");
            return stop(DATA_UNAVAILABLE_REPLY, null);
        }

        List<BiTableMeta> metas = dataProvider.getTableMetas(req.getIdentity());
        if (metas.isEmpty()) {
            return stop(NO_DATA_REPLY, null);
        }

        AiChatChunk queryChunk = chatGateway.complete(AiChatRequest.of(
                promptBuilder.queryMessages(req.getIdentity(), metas, req.getMessage())));
        log.info("BI 第一轮 AI 返回: {}", queryChunk.content());

        return Flux.just(new AiChatChunk("", null, queryChunk.usage()))
                .concatWith(Flux.defer(() -> executeQuery(req, dataProvider, metas, queryChunk.content())));
    }

    private Flux<AiChatChunk> executeQuery(AiAgentChatReq req, BiDataProvider dataProvider,
                                           List<BiTableMeta> metas, String content) {
        BiQueryRequest query = queryValidator.parse(content);
        if (query == null) {
            return stop(content, null);
        }

        String violation = queryValidator.validate(query, metas);
        if (violation != null) {
            log.warn("BI 查询白名单校验不过: {}", violation);
            return stop(REJECT_REPLY, null);
        }
        query = queryValidator.clampLimit(query);

        List<Map<String, Object>> rows;
        try {
            rows = dataProvider.assembleAndQuery(query.getClassName(), req.getIdentity(), req.getAccountId(), query);
            log.info("BI 查询返回 {} 行", rows.size());
        } catch (Exception e) {
            log.error("BI 查询执行失败", e);
            return stop(QUERY_FAIL_REPLY, null);
        }
        if (rows.isEmpty()) {
            return stop(EMPTY_RESULT_REPLY, null);
        }

        Map<String, String> labels = resultRenderer.fieldLabels(metas);
        String table = resultRenderer.renderTable(rows, labels, query);
        AiChatRequest summaryRequest = AiChatRequest.of(
                promptBuilder.summaryMessages(req.getMessage(), query, rows, labels));
        StringBuilder summary = new StringBuilder();
        return Flux.defer(() -> chatGateway.stream(summaryRequest))
                .map(chunk -> new AiChatChunk(chunk.content(), null, chunk.usage()))
                .doOnNext(chunk -> {
                    if (chunk.content() != null) {
                        summary.append(chunk.content());
                    }
                })
                .concatWith(Flux.defer(() -> {
                    // 解读为空时只发表格（表格也为空给占位话术），否则解读后追加表格
                    String ending;
                    if (summary.toString().isBlank()) {
                        ending = table.isBlank() ? "暂无相关数据" : table;
                    } else {
                        ending = table.isBlank() ? "" : "\n\n" + table;
                    }
                    return stop(ending, null);
                }));
    }

    /**
     * 单帧收口（本轮结束帧，带上已消耗的 token 用量）
     *
     * @param content 下发文本
     * @param usage   本轮 token 用量，无则为空
     * @return 结束增量
     */
    private Flux<AiChatChunk> stop(String content, AiTokenUsage usage) {
        return Flux.just(new AiChatChunk(content, "STOP", usage));
    }
}
