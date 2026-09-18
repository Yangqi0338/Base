package com.newzkl.platform.base.biz.ai.action.controller.strategy;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiTokenApi;
import com.newzkl.platform.base.biz.ai.domain.bi.BiDomain;
import com.newzkl.platform.base.biz.ai.domain.metering.AiMeteringDomain;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatRes;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

/**
 * BI 助手策略 — 特殊：不走 LLM 流式，直接查库返回结构化数据
 * <p>重写 {@link #doChat} 绕过 StreamHelper，直接调 BiDomain.chat() + markdown 表格。</p>
 *
 * @author KC
 */
@Component
public class BiAssistantStrategy extends AbsAiAssistantStrategy {

    private final BiDomain biDomain;

    public BiAssistantStrategy(AiChatGateway chatGateway, BiDomain biDomain,
                               AiTokenApi aiTokenApi, AiMeteringDomain meteringDomain) {
        super(chatGateway, aiTokenApi, meteringDomain);
        this.biDomain = biDomain;
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.BI_ASSISTANT;
    }

    @Override
    protected void doChat(AiSseEmitter sse, String message, String sessionId, Long accountId,
                          AccountEnum.Identity identity, AccountEnum.Client client) throws Exception {
        long start = System.currentTimeMillis();
        BiChatReq biReq = new BiChatReq(message, identity, accountId, client);
        BiChatRes result = biDomain.chat(biReq);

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

        sse.sendMarkdown(md.toString());
        sse.sendDone();
        // BI 走查库不走 LLM 流式，token 未知（null），只落调用日志不扣费
        meter(sessionId, accountId, identity, client, null,
                System.currentTimeMillis() - start, true, null);
    }

    private String mdCell(Object val) {
        if (val == null) return "-";
        return String.valueOf(val).replace("|", "\\|").replace("\n", " ").replace("\r", "");
    }
}
