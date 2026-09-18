package com.newzkl.platform.base.biz.ai.infrastructure.bi;

import com.newzkl.platform.base.biz.ai.domain.bi.BiDomain;
import com.newzkl.platform.base.biz.ai.domain.bi.BiDataProvider;
import com.newzkl.platform.base.biz.ai.domain.bi.meta.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.domain.bi.meta.BiTableMeta;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatRes;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import groovy.lang.Lazy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * BI 助理 Domain 实现（元数据驱动，两轮对话）
 *
 * <p>核心流程：
 * ① BiDataProvider.getTableMetas() 获取宽表元数据
 * ② 构建系统提示词（注入元数据 schema + 派生指标）
 * ③ AI 组装查询请求（BiQueryRequest JSON）
 * ④ BiDataProvider.assembleAndQuery() 执行查询
 * ⑤ AI 解读查询结果 → markdown</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BiDomainImpl implements BiDomain {

    @Lazy
    @Autowired(required = false)
    private BiDataProvider dataProvider;
    private final AiChatGateway chatGateway;

    @Override
    public Flux<String> chatStream(BiChatReq req) {
        return Flux.defer(() -> {
            BiChatRes res = chat(req);
            return Flux.just(res.summary() != null ? res.summary() : "无结果");
        });
    }

    @Override
    public BiChatRes chat(BiChatReq req) {
        String identity = req.identity() != null ? req.identity().name() : "UNKNOWN";
        Long accountId = req.accountId();

        // ① 获取当前身份的宽表元数据
        List<BiTableMeta> metas = dataProvider.getTableMetas(identity);
        if (metas.isEmpty()) {
            return new BiChatRes(null, "当前身份暂无可查询的 BI 数据", List.of(), 0);
        }

        // ② 构建系统提示词（注入元数据 schema）
        String systemPrompt = buildSystemPrompt(identity, metas);

        // ③ 第一轮对话：AI 组装查询请求
        String queryPrompt = "请根据以下用户问题，组装查询请求（返回 JSON）或直接回答：\n\n" + req.message();
        String queryResponse = chatGateway.complete(AiChatRequest.of(
                List.of(
                        new AiChatMessage(AiChatRole.SYSTEM, systemPrompt),
                        new AiChatMessage(AiChatRole.USER, queryPrompt)
                )
        ));
        log.info("BI 第一轮 AI 返回: {}", queryResponse);

        // ④ 解析 AI 返回的 JSON → BiQueryRequest
        BiQueryRequest query = parseQueryRequest(queryResponse);
        if (query == null) {
            return new BiChatRes(null, queryResponse, List.of(), 0);
        }

        // ⑤ 执行查询
        List<Map<String, Object>> rows;
        try {
            rows = dataProvider.assembleAndQuery(query.className(), identity, accountId, query);
            log.info("BI 查询返回 {} 行", rows.size());
        } catch (Exception e) {
            log.error("BI 查询执行失败", e);
            rows = List.of(Map.of("error", e.getMessage()));
        }

        // ⑥ 第二轮对话：AI 解读查询结果
        String summaryPrompt = buildSummaryPrompt(req.message(), rows);
        String summary = chatGateway.complete(AiChatRequest.of(
                List.of(
                        new AiChatMessage(AiChatRole.SYSTEM, "你是数据分析助理，用简洁中文解读查询结果，使用 markdown 格式。数值保留2位小数。"),
                        new AiChatMessage(AiChatRole.USER, summaryPrompt)
                )
        ));

        return new BiChatRes(null, summary, rows, rows.size());
    }

    // ==================== 提示词构建 ====================

    private String buildSystemPrompt(String identity, List<BiTableMeta> metas) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是供应链平台的BI数据分析助理，服务于").append(identityName(identity)).append("。\n\n");
        sb.append("## 可查询的数据表\n\n");

        for (BiTableMeta meta : metas) {
            sb.append("### ").append(meta.description()).append("（className: `").append(meta.className()).append("`）\n\n");

            if (!meta.metricFields().isEmpty()) {
                sb.append("**可查询指标：**\n");
                for (var f : meta.metricFields()) {
                    sb.append("- `").append(f.name()).append("`（").append(f.description());
                    if (f.unit() != null) sb.append("，单位：").append(f.unit());
                    sb.append("）");
                    if (f.aiHint() != null) sb.append(" — ").append(f.aiHint());
                    sb.append("\n");
                }
            }

            if (!meta.windowFields().isEmpty()) {
                sb.append("**可分组维度：**\n");
                for (var f : meta.windowFields()) {
                    sb.append("- `").append(f.name()).append("`（").append(f.description());
                    if (f.aiHint() != null) sb.append(" — ").append(f.aiHint());
                    sb.append("）\n");
                }
            }

            if (meta.filterFields() != null && !meta.filterFields().isEmpty()) {
                sb.append("**可过滤条件：**\n");
                for (var f : meta.filterFields()) {
                    sb.append("- `").append(f.name()).append("`（").append(f.description());
                    if (f.aiHint() != null) sb.append(" — ").append(f.aiHint());
                    sb.append("）\n");
                }
            }

            if (!meta.timeFields().isEmpty()) {
                sb.append("**时间范围：**\n");
                for (var f : meta.timeFields()) {
                    sb.append("- `").append(f.name()).append("`（").append(f.description());
                    if (f.defaultValue() != null) sb.append("，默认：").append(f.defaultValue());
                    sb.append("）");
                    if (f.aiHint() != null) sb.append(" — ").append(f.aiHint());
                    sb.append("\n");
                }
            }

            if (!meta.derivedMetrics().isEmpty()) {
                sb.append("**派生指标（自动计算）：**\n");
                for (var d : meta.derivedMetrics()) {
                    sb.append("- `").append(d.name()).append("` = `").append(d.formula()).append("`");
                    if (d.unit() != null) sb.append("（").append(d.unit()).append("）");
                    if (d.aiHint() != null) sb.append(" — ").append(d.aiHint());
                    sb.append("\n");
                }
            }
            sb.append("\n");
        }

        sb.append("## 查询协议\n\n");
        sb.append("当你需要查询数据时，返回如下 JSON 格式（不要包含其他文字）：\n");
        sb.append("```json\n");
        sb.append("{\"className\":\"com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierGoodsSalesDO\",");
        sb.append("\"selectFields\":[\"spuId\",\"spuName\",\"salesCount\",\"salesAmount\"],");
        sb.append("\"groupByFields\":[\"spuId\",\"spuName\"],");
        sb.append("\"orderBy\":[{\"field\":\"salesAmount\",\"direction\":\"desc\"}],");
        sb.append("\"limit\":10}\n```\n\n");
        sb.append("如果用户的问题不需要查询数据，直接用自然语言回答，不要返回 JSON。\n\n");
        sb.append("## 规则\n");
        sb.append("1. 只使用上述列出的字段\n");
        sb.append("2. 必传条件由系统自动注入\n");
        sb.append("3. 回复使用 markdown 格式\n");

        return sb.toString();
    }

    private String buildSummaryPrompt(String userMessage, List<Map<String, Object>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("用户问题：").append(userMessage).append("\n\n");
        sb.append("查询结果（").append(rows.size()).append(" 行）：\n");

        if (rows.isEmpty()) {
            sb.append("（无数据）\n");
        } else {
            var headers = rows.get(0).keySet();
            sb.append("| ").append(String.join(" | ", headers)).append(" |\n");
            sb.append("| ").append(headers.stream().map(h -> "---").collect(Collectors.joining(" | "))).append(" |\n");
            int limit = Math.min(rows.size(), 50);
            for (int i = 0; i < limit; i++) {
                var row = rows.get(i);
                sb.append("| ");
                sb.append(headers.stream().map(h -> mdCell(row.get(h))).collect(Collectors.joining(" | ")));
                sb.append(" |\n");
            }
        }

        sb.append("\n请用简洁中文解读以上数据，使用 markdown 格式。");
        return sb.toString();
    }

    private BiQueryRequest parseQueryRequest(String response) {
        if (response == null || response.isBlank()) return null;
        String json = extractJson(response);
        if (json == null) return null;
        try {
            if (json.contains("\"className\"")) {
                log.info("BI 查询请求: {}", json);
                // TODO: 用 hutool JSONUtil 解析 BiQueryRequest
                return null;
            }
            return null;
        } catch (Exception e) {
            log.warn("BI 查询请求解析失败: {}", json, e);
            return null;
        }
    }

    private String extractJson(String text) {
        int start = text.indexOf("```json");
        if (start >= 0) {
            start = text.indexOf("\n", start) + 1;
            int end = text.indexOf("```", start);
            if (end > start) return text.substring(start, end).trim();
        }
        start = text.indexOf("{");
        if (start >= 0) {
            int end = text.lastIndexOf("}");
            if (end > start) return text.substring(start, end + 1).trim();
        }
        return null;
    }

    private String mdCell(Object val) {
        if (val == null) return "-";
        return String.valueOf(val).replace("|", "\\|").replace("\n", " ").replace("\r", "");
    }

    private String identityName(String identity) {
        return switch (identity != null ? identity : "") {
            case "PLATFORM" -> "平台管理员";
            case "EMP" -> "平台员工";
            case "PARTNER" -> "运营商";
            case "CHANNEL" -> "渠道商";
            case "SUPPLIER" -> "供应商";
            case "MEMBER" -> "会员";
            default -> "用户";
        };
    }
}
