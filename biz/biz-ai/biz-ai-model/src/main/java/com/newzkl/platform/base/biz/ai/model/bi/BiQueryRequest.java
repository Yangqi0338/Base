package com.newzkl.platform.base.biz.ai.model.bi;

import java.time.LocalDateTime;
import java.util.List;

/**
 * BI 查询请求（AI 组装的查询条件，传给 BiDataProvider）
 *
 * @param className     宽表 DO 的全限定类名（对应 BiTableMeta.className）
 * @param selectFields  要查询的字段列表
 * @param conditions    过滤条件 [{field, op, value}]
 * @param groupByFields 分组字段列表
 * @param orderBy       排序 [{field, direction}]
 * @param limit         返回条数限制
 * @param dateFrom      时间范围起始（可选）
 * @param dateTo        时间范围结束（可选）
 * @author KC
 */
public record BiQueryRequest(
        String className,
        List<String> selectFields,
        List<Condition> conditions,
        List<String> groupByFields,
        List<OrderBy> orderBy,
        Integer limit,
        LocalDateTime dateFrom,
        LocalDateTime dateTo
) {

    /**
     * 过滤条件
     */
    public record Condition(String field, String op, Object value) {}

    /**
     * 排序项
     */
    public record OrderBy(String field, String direction) {}
}
