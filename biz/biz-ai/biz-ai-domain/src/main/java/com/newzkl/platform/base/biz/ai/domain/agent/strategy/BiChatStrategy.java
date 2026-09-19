package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.spi.BiDataProvider;
import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest.Condition;
import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest.OrderBy;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta.FieldMeta;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * BI 助理策略（元数据驱动两轮对话：组装查询 → 校验 → 执行 → 解读，非 LLM 流式）
 *
 * <p>核心流程：
 * ① {@link BiDataProvider#getTableMetas} 获取宽表元数据
 * ② 构建系统提示词（注入元数据 schema + 派生指标）
 * ③ AI 组装查询请求（BiQueryRequest JSON）
 * ④ 解析 JSON + 白名单校验（className/字段级，防越权与幻觉）+ limit 钳制
 * ⑤ {@link BiDataProvider#assembleAndQuery} 执行查询
 * ⑥ AI 解读查询结果（注入实际执行口径与字段业务名）→ 渲染为单个 markdown chunk 输出</p>
 *
 * <p>容错口径：查询失败/空结果/校验不过均短路返回对应话术，不进入第二轮 AI 解读</p>
 * <p>对外表达：解读话术与结果表格只呈现中文业务名称，不输出字段名、表名、SQL、条数与系统状态</p>
 * <p>BiDataProvider 为可选装配扩展点（plugin-bi 侧实现），未装配时返回不可用提示</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BiChatStrategy implements AiAgentChatStrategy {

    /** 查询条数上限（防大结果集拖垮链路） */
    private static final int MAX_LIMIT = 200;

    /** 查询条数默认值（AI 未指定时） */
    private static final int DEFAULT_LIMIT = 50;

    /** 第二轮解读系统提示词（固定回答模板 + 客户可见护栏） */
    private static final String SUMMARY_SYSTEM_PROMPT = """
            你是面向业务用户的经营数据分析助理，基于实际执行的查询结果回答用户问题。

            按以下模板输出（某部分无内容则整段省略）：
            **结论**
            一句话回答用户所问的指标

            **关键数据**
            - 指标名称：数值

            **数据口径**
            一句话说明统计范围（时间范围与统计对象），用业务语言表述

            输出要求：
            - 数值保留 2 位小数，金额注明单位
            - 指标与维度一律使用中文业务名称，禁止出现英文字段名、表名、类名、SQL 或查询实现描述
            - 关键数据只列用户问到的指标，查询结果里存在但用户没问的指标一律不列
            - 不要自己输出表格或整行明细，只需给出结论、关键数据与口径，明细表格由系统统一呈现
            - 不输出风险提示、异常归因、数据质量推测（如"可能是测试单""支付异常""需结合业务规则判断"），也不要猜测原因
            - 不提及查询条数、分组方式、过滤条件是否为空等实现细节，不输出系统状态
            - 不使用 emoji 与警示符号
            - 数据为空时说明"暂无相关数据"，不解释技术原因，不编造数据
            """;

    private final AiChatGateway chatGateway;

    /** BI 数据来源扩展点（plugin-bi 侧实现，可选装配） */
    @Lazy
    @Autowired(required = false)
    private BiDataProvider dataProvider;

    @Override
    public AiAgentType agentType() {
        return AiAgentType.BI_ASSISTANT;
    }

    /**
     * 两轮对话完成后以单个 markdown chunk 输出（客户可见文本，不含实现细节）
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return Flux.defer(() -> {
            String markdown = chat(new BiChatReq(
                    req.message(), req.identity(), req.accountId(), req.client()));
            return Flux.just(new AiChatChunk(markdown, "STOP"));
        });
    }

    /**
     * BI 对话（第一轮 AI 组装查询，校验执行后第二轮 AI 解读）
     *
     * @return 面向业务用户的 markdown 答复（失败与无结果同样返回可读话术，不暴露系统细节）
     */
    private String chat(BiChatReq req) {
        AccountEnum.Identity identity = req.identity();
        Long accountId = req.accountId();

        // 数据源未装配（plugin-bi 未部署）直接短路
        if (dataProvider == null) {
            log.error("BI 数据源未装配");
            return "抱歉，数据查询服务暂时不可用，请稍后再试";
        }

        // ① 获取当前身份的宽表元数据
        List<BiTableMeta> metas = dataProvider.getTableMetas(identity);
        if (metas.isEmpty()) {
            return "你当前还没有可查询的经营数据";
        }
        Map<String, String> labels = fieldLabels(metas);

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

        // ④ 解析 JSON → BiQueryRequest（非 JSON 走直接回答）
        BiQueryRequest query = parseQueryRequest(queryResponse);
        if (query == null) {
            return queryResponse;
        }

        // ⑤ 白名单校验（className + 字段级）+ limit 钳制
        String violation = validateQuery(query, metas);
        if (violation != null) {
            log.warn("BI 查询白名单校验不过: {}", violation);
            return "这个问题我暂时回答不了，换个说法或调整一下范围再试试";
        }
        query = clampLimit(query);

        // ⑥ 执行查询（失败/空结果短路，不进入第二轮 AI）
        List<Map<String, Object>> rows;
        try {
            rows = dataProvider.assembleAndQuery(query.className(), identity, accountId, query);
            log.info("BI 查询返回 {} 行", rows.size());
        } catch (Exception e) {
            log.error("BI 查询执行失败", e);
            return "抱歉，暂时无法获取该数据，请稍后重试";
        }
        if (rows.isEmpty()) {
            return "暂无相关数据，可以换个时间范围或条件再问我";
        }

        // ⑦ 第二轮对话：AI 解读（注入实际执行口径与字段业务名）
        String summaryPrompt = buildSummaryPrompt(req.message(), query, rows, labels);
        String summary = chatGateway.complete(AiChatRequest.of(
                List.of(
                        new AiChatMessage(AiChatRole.SYSTEM, SUMMARY_SYSTEM_PROMPT),
                        new AiChatMessage(AiChatRole.USER, summaryPrompt)
                )
        ));

        String table = renderTable(rows, labels, query);
        if (summary == null || summary.isBlank()) {
            return table.isBlank() ? "暂无相关数据" : table;
        }
        return table.isBlank() ? summary : summary + "\n\n" + table;
    }

    // ==================== 提示词构建 ====================

    /**
     * 系统提示词（身份 + 宽表 schema + 查询协议）
     */
    private String buildSystemPrompt(AccountEnum.Identity identity, List<BiTableMeta> metas) {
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
        sb.append("2. selectFields 只放回答该问题必需的字段：只问一个指标就只选该指标，严禁顺带选取其他指标或整表字段\n");
        sb.append("3. 必传条件由系统自动注入\n");
        sb.append("4. 直接回答用户时使用中文业务名称，不要出现英文字段名、表名、类名或 SQL\n");

        return sb.toString();
    }

    /**
     * 第二轮提示词（用户问题 + 实际执行口径 + 字段业务名 + 查询结果表格）
     */
    private String buildSummaryPrompt(String userMessage, BiQueryRequest query, List<Map<String, Object>> rows,
                                      Map<String, String> labels) {
        StringBuilder sb = new StringBuilder();
        sb.append("用户问题：").append(userMessage).append("\n\n");
        sb.append("实际执行的查询：").append(describeQuery(query)).append("\n\n");

        var headers = rows.get(0).keySet();
        sb.append("字段业务名称对照（对用户只能使用业务名称，禁止出现英文标识）：\n");
        for (String header : headers) {
            sb.append("- ").append(header).append(" = ").append(businessName(labels, header)).append("\n");
        }

        sb.append("\n查询结果（").append(rows.size()).append(" 条）：\n");
        sb.append("| ").append(String.join(" | ", headers)).append(" |\n");
        sb.append("| ").append(headers.stream().map(h -> "---").collect(Collectors.joining(" | "))).append(" |\n");
        int limit = Math.min(rows.size(), 50);
        for (int i = 0; i < limit; i++) {
            var row = rows.get(i);
            sb.append("| ");
            sb.append(headers.stream().map(h -> mdCell(row.get(h))).collect(Collectors.joining(" | ")));
            sb.append(" |\n");
        }

        sb.append("\n请基于以上口径与数据解读，只输出用户问题需要的业务结论");
        return sb.toString();
    }

    // ==================== 查询请求解析与校验 ====================

    /**
     * 解析 AI 返回的查询请求 JSON（非 JSON/解析失败返回 null，走直接回答分支）
     */
    private BiQueryRequest parseQueryRequest(String response) {
        if (response == null || response.isBlank()) return null;
        String json = extractJson(response);
        if (json == null) return null;
        try {
            if (!json.contains("\"className\"")) {
                return null;
            }
            log.info("BI 查询请求: {}", json);
            JSONObject obj = JSONUtil.parseObj(json);
            return new BiQueryRequest(
                    obj.getStr("className"),
                    strList(obj, "selectFields"),
                    parseConditions(obj.getJSONArray("conditions")),
                    strList(obj, "groupByFields"),
                    parseOrderBy(obj.getJSONArray("orderBy")),
                    obj.getInt("limit"),
                    parseTime(obj.getStr("dateFrom")),
                    parseTime(obj.getStr("dateTo"))
            );
        } catch (Exception e) {
            log.warn("BI 查询请求解析失败: {}", json, e);
            return null;
        }
    }

    /**
     * JSON 数组 → 过滤条件列表
     */
    private List<Condition> parseConditions(JSONArray arr) {
        if (arr == null || arr.isEmpty()) return List.of();
        return arr.stream()
                .filter(JSONObject.class::isInstance)
                .map(JSONObject.class::cast)
                .map(c -> new Condition(c.getStr("field"), c.getStr("op"), c.get("value")))
                .toList();
    }

    /**
     * JSON 数组 → 排序项列表
     */
    private List<OrderBy> parseOrderBy(JSONArray arr) {
        if (arr == null || arr.isEmpty()) return List.of();
        return arr.stream()
                .filter(JSONObject.class::isInstance)
                .map(JSONObject.class::cast)
                .map(o -> new OrderBy(o.getStr("field"), o.getStr("direction")))
                .toList();
    }

    /**
     * JSON 数组 → 字符串列表
     */
    private List<String> strList(JSONObject obj, String key) {
        JSONArray arr = obj.getJSONArray(key);
        if (arr == null || arr.isEmpty()) return List.of();
        return arr.toList(String.class);
    }

    /**
     * 字符串 → LocalDateTime（支持日期与日期时间，失败返回 null）
     */
    private LocalDateTime parseTime(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return LocalDateTimeUtil.parse(text.trim());
        } catch (Exception e) {
            log.warn("BI 查询时间解析失败: {}", text);
            return null;
        }
    }

    /**
     * 白名单校验（className 必须命中元数据，查询涉及字段必须在元数据字段集内）
     *
     * @return 校验通过返回 null，否则返回违规描述
     */
    private String validateQuery(BiQueryRequest query, List<BiTableMeta> metas) {
        BiTableMeta meta = metas.stream()
                .filter(m -> m.className().equals(query.className()))
                .findFirst()
                .orElse(null);
        if (meta == null) {
            return "不支持的数据表 " + query.className();
        }

        Set<String> allowed = allowedFields(meta);
        for (String f : query.selectFields()) {
            if (!allowed.contains(f)) return "查询字段 " + f + " 不在可查范围";
        }
        for (String f : query.groupByFields()) {
            if (!allowed.contains(f)) return "分组字段 " + f + " 不在可查范围";
        }
        for (Condition c : query.conditions()) {
            if (!allowed.contains(c.field())) return "过滤字段 " + c.field() + " 不在可查范围";
        }
        for (OrderBy o : query.orderBy()) {
            if (!allowed.contains(o.field())) return "排序字段 " + o.field() + " 不在可查范围";
        }
        return null;
    }

    /**
     * 元数据全部可查字段（五类基础字段 + 派生指标名）
     */
    private Set<String> allowedFields(BiTableMeta meta) {
        Set<String> fields = new HashSet<>();
        Stream.of(meta.requiredConditions(), meta.windowFields(), meta.filterFields(),
                        meta.metricFields(), meta.timeFields())
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(FieldMeta::name)
                .forEach(fields::add);
        if (meta.derivedMetrics() != null) {
            meta.derivedMetrics().forEach(d -> fields.add(d.name()));
        }
        return fields;
    }

    /**
     * limit 钳制（未指定给默认值，超过上限压到上限）
     */
    private BiQueryRequest clampLimit(BiQueryRequest query) {
        Integer limit = query.limit();
        if (limit == null || limit <= 0) {
            limit = DEFAULT_LIMIT;
        } else if (limit > MAX_LIMIT) {
            limit = MAX_LIMIT;
        }
        return new BiQueryRequest(query.className(), query.selectFields(), query.conditions(),
                query.groupByFields(), query.orderBy(), limit, query.dateFrom(), query.dateTo());
    }

    /**
     * 实际执行查询的口径描述（注入第二轮提示词，确保解读口径一致）
     */
    private String describeQuery(BiQueryRequest q) {
        StringBuilder sb = new StringBuilder();
        sb.append("select ").append(q.selectFields().isEmpty() ? "*" : String.join(", ", q.selectFields()));
        if (!q.conditions().isEmpty()) {
            sb.append(" where ").append(q.conditions().stream()
                    .map(c -> c.field() + " " + c.op() + " " + c.value())
                    .collect(Collectors.joining(" and ")));
        }
        if (!q.groupByFields().isEmpty()) {
            sb.append(" group by ").append(String.join(", ", q.groupByFields()));
        }
        if (!q.orderBy().isEmpty()) {
            sb.append(" order by ").append(q.orderBy().stream()
                    .map(o -> o.field() + " " + o.direction())
                    .collect(Collectors.joining(", ")));
        }
        sb.append(" limit ").append(q.limit());
        if (q.dateFrom() != null || q.dateTo() != null) {
            sb.append("，时间范围 [").append(q.dateFrom()).append(" ~ ").append(q.dateTo()).append("]");
        }
        return sb.toString();
    }

    /**
     * 从 AI 回复中提取 JSON（优先 ```json 代码块，退化到裸大括号）
     */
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

    // ==================== 结果渲染 ====================

    /**
     * 查询结果 → 业务可读 markdown 表格（表头用中文业务名，最多展示 50 条）
     *
     * <p>单行且无分组维度属于汇总类提问，指标已由解读话术承载，不再铺整行宽表</p>
     *
     * @return 无需呈现表格时返回空串
     */
    private String renderTable(List<Map<String, Object>> rows, Map<String, String> labels, BiQueryRequest query) {
        if (rows.size() == 1 && query.groupByFields().isEmpty()) {
            return "";
        }

        StringBuilder md = new StringBuilder();
        var headers = rows.get(0).keySet();

        md.append("| ").append(headers.stream().map(h -> businessName(labels, h))
                .collect(Collectors.joining(" | "))).append(" |\n");
        md.append("| ").append(headers.stream().map(h -> "---").collect(Collectors.joining(" | "))).append(" |\n");

        int limit = Math.min(rows.size(), 50);
        for (int i = 0; i < limit; i++) {
            var row = rows.get(i);
            md.append("| ");
            md.append(headers.stream().map(h -> mdCell(row.get(h))).collect(Collectors.joining(" | ")));
            md.append(" |\n");
        }
        if (rows.size() > 50) {
            md.append("\n> 结果较多，仅展示前 50 条");
        }

        return md.toString();
    }

    /**
     * 全部元数据字段 → 中文业务名映射（表头与解读提示词共用）
     */
    private Map<String, String> fieldLabels(List<BiTableMeta> metas) {
        Map<String, String> labels = new LinkedHashMap<>();
        for (BiTableMeta meta : metas) {
            Stream.of(meta.requiredConditions(), meta.windowFields(), meta.filterFields(),
                            meta.metricFields(), meta.timeFields())
                    .filter(Objects::nonNull)
                    .flatMap(List::stream)
                    .forEach(f -> labels.putIfAbsent(f.name(), businessName(f.description(), f.unit())));
            if (meta.derivedMetrics() != null) {
                meta.derivedMetrics().forEach(d -> labels.putIfAbsent(d.name(),
                        businessName(d.aiHint() != null ? d.aiHint() : d.name(), d.unit())));
            }
        }
        return labels;
    }

    /**
     * 字段业务名（未登记的字段用占位名，避免把英文标识暴露给用户）
     */
    private String businessName(Map<String, String> labels, String field) {
        return labels.getOrDefault(field, "指标");
    }

    /**
     * 业务名（描述 + 可选单位）
     */
    private String businessName(String description, String unit) {
        String name = description != null && !description.isBlank() ? description : "指标";
        return unit != null && !unit.isBlank() ? name + "（" + unit + "）" : name;
    }

    /**
     * markdown 表格单元格转义
     */
    private String mdCell(Object val) {
        if (val == null) return "-";
        return String.valueOf(val).replace("|", "\\|").replace("\n", " ").replace("\r", "");
    }

    /**
     * 身份 → 中文名
     */
    private String identityName(AccountEnum.Identity identity) {
        return identity != null ? identity.getValue() : "用户";
    }
}
