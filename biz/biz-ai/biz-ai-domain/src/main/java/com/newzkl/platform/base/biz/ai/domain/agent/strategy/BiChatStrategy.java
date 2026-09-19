package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.domain.bi.BiDomain;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatRes;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * BI 助理策略（结构化查询 → markdown 报表，非 LLM 流式）
 *
 * <p>调 {@link BiDomain} 两轮对话（组装查询 + 解读结果），
 * 渲染为单个 markdown chunk 输出，token 未知不参与计量用量</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class BiChatStrategy implements AiAgentChatStrategy {

    private final BiDomain biDomain;

    @Override
    public AiAgentType agentType() {
        return AiAgentType.BI_ASSISTANT;
    }

    /**
     * 同步查询后以单个 markdown chunk 输出
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return Flux.defer(() -> {
            BiChatRes result = biDomain.chat(new BiChatReq(
                    req.message(), req.identity(), req.accountId(), req.client()));
            return Flux.just(new AiChatChunk(renderBiMarkdown(result), "STOP"));
        });
    }

    /**
     * BI 查询结果 → markdown（解读 + SQL + 表格，最多展示 50 行）
     */
    private String renderBiMarkdown(BiChatRes result) {
        StringBuilder md = new StringBuilder();

        if (result.summary() != null && !result.summary().isBlank()) {
            md.append(result.summary()).append("\n\n");
        }

        if (result.sql() != null && !result.sql().isBlank()) {
            md.append("**执行的 SQL：**\n```sql\n").append(result.sql()).append("\n```\n\n");
        }

        if (result.rows() != null && !result.rows().isEmpty()) {
            var headers = result.rows().get(0).keySet();
            md.append("| ").append(String.join(" | ", headers)).append(" |\n");
            md.append("| ").append(headers.stream().map(h -> "---").reduce((a, b) -> a + " | " + b).orElse("")).append(" |\n");

            int limit = Math.min(result.rows().size(), 50);
            for (int i = 0; i < limit; i++) {
                var row = result.rows().get(i);
                md.append("| ");
                md.append(headers.stream().map(h -> mdCell(row.get(h))).reduce((a, b) -> a + " | " + b).orElse(""));
                md.append(" |\n");
            }
            if (result.rows().size() > 50) {
                md.append("\n> 共 ").append(result.rowCount()).append(" 行，仅展示前 50 行");
            }
        } else {
            md.append("> 查询无结果");
        }

        return md.toString();
    }

    /**
     * markdown 表格单元格转义
     */
    private String mdCell(Object val) {
        if (val == null) return "-";
        return String.valueOf(val).replace("|", "\\|").replace("\n", " ").replace("\r", "");
    }
}
