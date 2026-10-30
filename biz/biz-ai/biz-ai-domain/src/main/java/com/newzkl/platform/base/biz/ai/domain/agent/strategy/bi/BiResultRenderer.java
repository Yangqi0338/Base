package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * BI 查询结果渲染（业务可读表格与字段业务名映射）
 *
 * <p>对用户只呈现中文业务名称，不输出英文字段名、表名或 SQL</p>
 *
 * @author KC
 */
@Component
public class BiResultRenderer {

    /**
     * 表格展示条数上限
     */
    private static final int TABLE_MAX_ROWS = 50;

    /**
     * 查询结果 → 业务可读 markdown 表格（表头用中文业务名）
     *
     * <p>单行且无分组维度属于汇总类提问，指标已由解读话术承载，不再铺整行宽表</p>
     *
     * @param rows  查询结果
     * @param labels 字段业务名映射
     * @param query 实际执行的查询请求
     * @return markdown 表格，无需呈现时返回空串
     */
    public String renderTable(List<Map<String, Object>> rows, Map<String, String> labels, BiQueryRequest query) {
        if (rows.size() == 1 && query.getGroupByFields().isEmpty()) {
            return "";
        }

        StringBuilder md = new StringBuilder();
        Set<String> headers = rows.get(0).keySet();

        md.append("| ").append(headers.stream().map(h -> businessName(labels, h))
                .collect(Collectors.joining(" | "))).append(" |\n");
        md.append("| ").append(headers.stream().map(h -> "---").collect(Collectors.joining(" | "))).append(" |\n");

        int limit = Math.min(rows.size(), TABLE_MAX_ROWS);
        for (int i = 0; i < limit; i++) {
            Map<String, Object> row = rows.get(i);
            md.append("| ");
            md.append(headers.stream().map(h -> mdCell(row.get(h))).collect(Collectors.joining(" | ")));
            md.append(" |\n");
        }
        if (rows.size() > TABLE_MAX_ROWS) {
            md.append("\n> 结果较多，仅展示前 ").append(TABLE_MAX_ROWS).append(" 条");
        }

        return md.toString();
    }

    /**
     * 全部元数据字段 → 中文业务名映射（表头与解读提示词共用）
     *
     * @param metas 当前身份可查的宽表元数据
     * @return 字段名到业务名的映射
     */
    public Map<String, String> fieldLabels(List<BiTableMeta> metas) {
        Map<String, String> labels = new LinkedHashMap<>();
        for (BiTableMeta meta : metas) {
            Stream.of(meta.getRequiredConditions(), meta.getWindowFields(), meta.getFilterFields(),
                            meta.getMetricFields(), meta.getTimeFields())
                    .filter(Objects::nonNull)
                    .flatMap(List::stream)
                    .forEach(f -> labels.putIfAbsent(f.getName(), businessName(f.getDescription(), f.getUnit())));
            if (meta.getDerivedMetrics() != null) {
                meta.getDerivedMetrics().forEach(d -> labels.putIfAbsent(d.getName(),
                        businessName(d.getAiHint() != null ? d.getAiHint() : d.getName(), d.getUnit())));
            }
        }
        return labels;
    }

    // ==================== 内部 ====================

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
        if (val == null) {
            return "-";
        }
        return String.valueOf(val).replace("|", "\\|").replace("\n", " ").replace("\r", "");
    }
}