package com.newzkl.platform.base.biz.ai.domain.agent;

import com.newzkl.platform.base.biz.ai.domain.bi.BiDomain;
import com.newzkl.platform.base.biz.ai.domain.metering.AiMeteringDomain;
import com.newzkl.platform.base.biz.ai.domain.shopping.ShoppingGuideDomain;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatRes;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideReq;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.ai.model.AiTokenUsage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * AI Agent 对话领域服务（业务核心：Agent 路由 + 提示词 + 对话编排 + 计量）
 *
 * <p>按 {@link AiAgentType} 路由对话流程：
 * BI 助理走结构化查询（{@link BiDomain}），购物导购走向量检索推荐
 * （{@link ShoppingGuideDomain}），选品/上品/通用助理走 LLM 流式对话</p>
 *
 * <p>计量口径：订阅时计时，完成/失败自动落 ai_call_log，失败不影响对话</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAgentChatDomain {

    /** 通用助理提示词 */
    private static final String GENERAL_PROMPT = """
            你是供应链平台的智能助理，帮助用户解答各类问题。
            你的能力：
            - 回答平台使用相关的常见问题
            - 帮助理解平台功能和操作流程
            - 提供专业的供应链知识建议

            约束：
            - 回复使用 markdown 格式，善用标题、列表、加粗、代码块
            - 答不出时坦诚告知，不臆造
            - 不泄露其他用户或租户的数据
            """;

    /** 选品助手提示词（渠道商） */
    private static final String SELECTION_PROMPT = """
            你是供应链平台的专业选品助手，服务于渠道商。
            你的能力：
            - 理解渠道商的选品需求（品类、人群、价格区间、风格）
            - 从商品库中检索匹配的商品（优先推荐相似度高的）
            - 综合分析并推荐，给出推荐理由和选品建议

            回复格式：
            ## 需求分析
            先简要分析用户需求

            ## 推荐商品
            | 商品 | 分类 | 推荐理由 |
            |---|---|---|
            | xxx | xxx | 相似度 xxx% |

            ## 选品建议
            给出综合建议

            约束：
            - 基于商品库真实数据推荐，不编造商品
            - 不泄露其他渠道商的选品数据
            - 回复使用 markdown 格式，善用表格对比
            """;

    /** 上品助手提示词（供应商） */
    private static final String LISTING_PROMPT = """
            你是供应链平台的上品助手，服务于供应商。
            你的职责：
            - 根据供应商提供的商品信息，生成商品标题、简介、卖点描述
            - 提取商品参数（规格/材质/尺寸等结构化数据）
            - 优化商品文案使其更具吸引力

            约束：
            - 生成内容符合平台规范，不夸大商品功能
            - 回复使用 markdown 格式，参数用表格展示
            - 答不出时坦诚告知

            输出格式：
            ## 商品标题
            xxx
            ## 商品简介
            xxx
            ## 核心卖点
            - 卖点1
            ## 商品参数
            | 参数 | 值 |
            |---|---|
            | 规格 | xxx |
            """;

    private final AiChatGateway chatGateway;
    private final AiMeteringDomain meteringDomain;
    private final BiDomain biDomain;
    private final ShoppingGuideDomain shoppingGuideDomain;

    /**
     * 流式对话（返回 token 增量流，完成/失败自动计量）
     */
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return Flux.defer(() -> {
            long start = System.currentTimeMillis();
            return metered(req, doChat(req), start);
        });
    }

    /**
     * 按 Agent 类型路由对话流程
     */
    private Flux<AiChatChunk> doChat(AiAgentChatReq req) {
        return switch (req.agentType()) {
            case BI_ASSISTANT -> biChat(req);
            case SHOPPING_GUIDE -> shoppingGuideChat(req);
            default -> llmChat(req);
        };
    }

    /**
     * LLM 流式对话（通用/选品/上品助理：系统提示词 + 用户消息）
     */
    private Flux<AiChatChunk> llmChat(AiAgentChatReq req) {
        List<AiChatMessage> messages = List.of(
                new AiChatMessage(AiChatRole.SYSTEM, systemPrompt(req.agentType())),
                new AiChatMessage(AiChatRole.USER, req.message())
        );
        return chatGateway.stream(AiChatRequest.of(messages));
    }

    /**
     * BI 助理对话（结构化查询 → markdown 报表，token 未知不参与计量用量）
     */
    private Flux<AiChatChunk> biChat(AiAgentChatReq req) {
        return Flux.defer(() -> {
            BiChatRes result = biDomain.chat(new BiChatReq(
                    req.message(), req.identity(), req.accountId(), req.client()));
            return Flux.just(new AiChatChunk(renderBiMarkdown(result), "STOP"));
        });
    }

    /**
     * 购物导购对话（Embedding 用户意图 + 向量检索商品 + LLM 推荐）
     */
    private Flux<AiChatChunk> shoppingGuideChat(AiAgentChatReq req) {
        ShoppingGuideReq guideReq = new ShoppingGuideReq();
        guideReq.setAccountId(req.accountId());
        guideReq.setMessage(req.message());
        return shoppingGuideDomain.chatStream(guideReq);
    }

    /**
     * 计量包装（完成/失败自动落 ai_call_log）
     */
    private Flux<AiChatChunk> metered(AiAgentChatReq req, Flux<AiChatChunk> flux, long start) {
        AtomicReference<AiTokenUsage> usageRef = new AtomicReference<>();
        return flux
                .doOnNext(chunk -> {
                    if (chunk.usage() != null) {
                        usageRef.set(chunk.usage());
                    }
                })
                .doOnComplete(() -> meter(req, usageRef.get(),
                        System.currentTimeMillis() - start, true, null))
                .doOnError(e -> meter(req, usageRef.get(),
                        System.currentTimeMillis() - start, false, e.getMessage()));
    }

    /**
     * 计量落账（失败不影响对话）
     */
    private void meter(AiAgentChatReq req, AiTokenUsage usage, long durationMs, boolean success, String errorMessage) {
        try {
            meteringDomain.recordChat(req.accountId(),
                    req.identity() != null ? req.identity().name() : null,
                    req.client() != null ? req.client().name() : null,
                    req.agentType().name(), req.sessionId(),
                    usage != null ? usage.promptTokens() : null,
                    usage != null ? usage.completionTokens() : null,
                    durationMs, success, errorMessage);
        } catch (Exception e) {
            log.warn("AI 计量失败（不影响主流程）: agentType={}, {}", req.agentType(), e.getMessage());
        }
    }

    /**
     * 按 Agent 类型取系统提示词
     */
    private String systemPrompt(AiAgentType agentType) {
        return switch (agentType) {
            case SELECTION -> SELECTION_PROMPT;
            case LISTING -> LISTING_PROMPT;
            default -> GENERAL_PROMPT;
        };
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
