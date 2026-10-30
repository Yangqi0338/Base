package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * BI 提示词构建（元数据 schema 注入、解读提示词、实际执行口径描述）
 *
 * @author KC
 */
@Component
public class BiPromptBuilder {

    /**
     * 一轮组装查询请求的指令前缀
     */
    static final String QUERY_INSTRUCTION = "请根据以下用户问题，组装查询请求（返回 JSON）或直接回答：";

    /**
     * 二轮解读系统提示词（固定回答模板 + 客户可见护栏）
     */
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

    /**
     * 一轮消息：组装查询请求的系统提示词（身份 + 宽表 schema + 查询协议）与用户问题
     *
     * @param identity 当前身份
     * @param metas    当前身份可查的宽表元数据
     * @param message  用户问题
     * @return 一轮对话消息
     */
    public List<AiChatMessage> queryMessages(AccountEnum.Identity identity, List<BiTableMeta> metas, String message) {
        return List.of(
                new AiChatMessage(AiChatRole.SYSTEM, systemPrompt(identity, metas)),
                new AiChatMessage(AiChatRole.USER, QUERY_INSTRUCTION + "\n\n" + message)
        );
    }

    /**
     * 二轮消息：解读提示词 + 用户问题 + 实际执行口径 + 字段业务名 + 查询结果
     *
     * @param userMessage 用户问题
     * @param query       实际执行的查询请求
     * @param rows        查询结果
     * @param labels      字段业务名映射
     * @return 二轮对话消息
     */
    public List<AiChatMessage> summaryMessages(String userMessage, BiQueryRequest query,
                                               List<Map<String, Object>> rows, Map<String, String> labels) {
        StringBuilder sb = new StringBuilder();
        sb.append("用户问题：").append(userMessage).append("\n\n");
        sb.append("实际执行的查询：").append(describeQuery(query)).append("\n\n");

        Set<String> headers = rows.get(0).keySet();
        sb.append("字段业务名称对照（对用户只能使用业务名称，禁止出现英文标识）：\n");
        for (String header : headers) {
            sb.append("- ").append(header).append(" = ").append(labels.getOrDefault(header, "指标")).append("\n");
        }

        sb.append("\n查询结果（").append(rows.size()).append(" 条）：\n");
        sb.append("| ").append(String.join(" | ", headers)).append(" |\n");
        sb.append("| ").append(headers.stream().map(h -> "---").collect(Collectors.joining(" | "))).append(" |\n");
        int limit = Math.min(rows.size(), 50);
        for (int i = 0; i < limit; i++) {
            Map<String, Object> row = rows.get(i);
            sb.append("| ");
            sb.append(headers.stream().map(h -> mdCell(row.get(h))).collect(Collectors.joining(" | ")));
            sb.append(" |\n");
        }

        sb.append("\n请基于以上口径与数据解读，只输出用户问题需要的业务结论");
        return List.of(
                new AiChatMessage(AiChatRole.SYSTEM, SUMMARY_SYSTEM_PROMPT),
                new AiChatMessage(AiChatRole.USER, sb.toString())
        );
    }

    /**
     * 系统提示词（身份 + 宽表 schema + 查询协议）
     */
    private String systemPrompt(AccountEnum.Identity identity, List<BiTableMeta> metas) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是供应链平台的BI数据分析助理，服务于").append(identityName(identity)).append("。\n\n");
        sb.append("## 可查询的数据表\n\n");

        for (BiTableMeta meta : metas) {
            sb.append("### ").append(meta.getDescription()).append("（className: `").append(meta.getClassName()).append("`）\n\n");

            if (!meta.getMetricFields().isEmpty()) {
                sb.append("**可查询指标：**\n");
                for (BiTableMeta.FieldMeta f : meta.getMetricFields()) {
                    sb.append("- `").append(f.getName()).append("`（").append(f.getDescription());
                    if (f.getUnit() != null) {
                        sb.append("，单位：").append(f.getUnit());
                    }
                    sb.append("）");
                    if (f.getAiHint() != null) {
                        sb.append(" — ").append(f.getAiHint());
                    }
                    sb.append("\n");
                }
            }

            if (!meta.getWindowFields().isEmpty()) {
                sb.append("**可分组维度：**\n");
                for (BiTableMeta.FieldMeta f : meta.getWindowFields()) {
                    sb.append("- `").append(f.getName()).append("`（").append(f.getDescription());
                    if (f.getAiHint() != null) {
                        sb.append(" — ").append(f.getAiHint());
                    }
                    sb.append("）\n");
                }
            }

            if (meta.getFilterFields() != null && !meta.getFilterFields().isEmpty()) {
                sb.append("**可过滤条件：**\n");
                for (BiTableMeta.FieldMeta f : meta.getFilterFields()) {
                    sb.append("- `").append(f.getName()).append("`（").append(f.getDescription());
                    if (f.getAiHint() != null) {
                        sb.append(" — ").append(f.getAiHint());
                    }
                    sb.append("）\n");
                }
            }

            if (!meta.getTimeFields().isEmpty()) {
                sb.append("**时间范围：**\n");
                for (BiTableMeta.FieldMeta f : meta.getTimeFields()) {
                    sb.append("- `").append(f.getName()).append("`（").append(f.getDescription());
                    if (f.getDefaultValue() != null) {
                        sb.append("，默认：").append(f.getDefaultValue());
                    }
                    sb.append("）");
                    if (f.getAiHint() != null) {
                        sb.append(" — ").append(f.getAiHint());
                    }
                    sb.append("\n");
                }
            }

            if (!meta.getDerivedMetrics().isEmpty()) {
                sb.append("**派生指标（自动计算）：**\n");
                for (BiTableMeta.DerivedMetric d : meta.getDerivedMetrics()) {
                    sb.append("- `").append(d.getName()).append("` = `").append(d.getFormula()).append("`");
                    if (d.getUnit() != null) {
                        sb.append("（").append(d.getUnit()).append("）");
                    }
                    if (d.getAiHint() != null) {
                        sb.append(" — ").append(d.getAiHint());
                    }
                    sb.append("\n");
                }
            }
            sb.append("\n");
        }

        sb.append("## 查询协议\n\n");
        sb.append("当你需要查询数据时，返回如下 JSON 格式（不要包含其他文字）：\n");
        sb.append("```json\n");
        sb.append("{\"className\":\"supplier_goods_sales\",");
        sb.append("\"selectFields\":[\"spuId\",\"salesCount\",\"salesAmount\"],");
        sb.append("\"groupByFields\":[\"spuId\"],");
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
     * 实际执行查询的口径描述（确保解读口径与执行一致）
     */
    private String describeQuery(BiQueryRequest q) {
        StringBuilder sb = new StringBuilder();
        sb.append("select ").append(q.getSelectFields().isEmpty() ? "*" : String.join(", ", q.getSelectFields()));
        if (!q.getConditions().isEmpty()) {
            sb.append(" where ").append(q.getConditions().stream()
                    .map(c -> c.getField() + " " + c.getOp() + " " + c.getValue())
                    .collect(Collectors.joining(" and ")));
        }
        if (!q.getGroupByFields().isEmpty()) {
            sb.append(" group by ").append(String.join(", ", q.getGroupByFields()));
        }
        if (!q.getOrderBy().isEmpty()) {
            sb.append(" order by ").append(q.getOrderBy().stream()
                    .map(o -> o.getField() + " " + o.getDirection())
                    .collect(Collectors.joining(", ")));
        }
        sb.append(" limit ").append(q.getLimit());
        if (q.getDateFrom() != null || q.getDateTo() != null) {
            sb.append("，时间范围 [").append(q.getDateFrom()).append(" ~ ").append(q.getDateTo()).append("]");
        }
        return sb.toString();
    }

    /**
     * markdown 表格单元格转义
     */
    private String mdCell(Object val) {
        if (val == null) {
            return "-";
        }
        return String.valueOf(val).replace("|", "\\|").replace("\n", " ").replace("\r", "");
    }

    /**
     * 身份 → 中文名
     */
    private String identityName(AccountEnum.Identity identity) {
        return identity != null ? identity.getValue() : "用户";
    }
}