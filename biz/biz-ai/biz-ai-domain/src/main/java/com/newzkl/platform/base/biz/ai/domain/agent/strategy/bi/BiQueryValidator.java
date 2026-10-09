package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.agent.support.LlmJsonSupport;
import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest.Condition;
import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest.OrderBy;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta.FieldMeta;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * BI 查询请求解析与校验（元数据白名单约束查询范围，条数上限保护链路）
 *
 * <p>白名单校验覆盖数据表与全部字段（含分组、过滤、排序），防止越权取数与模型幻觉；
 * 未登记字段、非法数据表一律判定为违规</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class BiQueryValidator {

    /** 查询条数上限（防大结果集拖垮链路）
     */
    private static final int MAX_LIMIT = 200;

    /** 查询条数默认值（模型未指定时）
     */
    private static final int DEFAULT_LIMIT = 50;

    /**
     * 解析模型返回的查询请求（非 JSON 或解析失败返回 null，走直接回答分支）
     *
     * @param response 模型返回文本
     * @return 查询请求，不可解析时返回 null
     */
    public BiQueryRequest parse(String response) {
        if (response == null || response.isBlank()) {
            return null;
        }
        String json = LlmJsonSupport.extractJson(response);
        if (json == null || !json.contains("\"className\"")) {
            return null;
        }
        try {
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
     * 白名单校验（数据表必须命中元数据，查询涉及字段必须在该表可查字段集内）
     *
     * @param query 查询请求
     * @param metas 当前身份可查的宽表元数据
     * @return 校验通过返回 null，否则返回违规描述
     */
    public String validate(BiQueryRequest query, List<BiTableMeta> metas) {
        BiTableMeta meta = metas.stream()
                .filter(m -> m.getClassName().equals(query.getClassName()))
                .findFirst()
                .orElse(null);
        if (meta == null) {
            return "不支持的数据表 " + query.getClassName();
        }

        Set<String> allowed = allowedFields(meta);
        for (String f : query.getSelectFields()) {
            if (!allowed.contains(f)) {
                return "查询字段 " + f + " 不在可查范围";
            }
        }
        for (String f : query.getGroupByFields()) {
            if (!allowed.contains(f)) {
                return "分组字段 " + f + " 不在可查范围";
            }
        }
        for (Condition c : query.getConditions()) {
            if (!allowed.contains(c.getField())) {
                return "过滤字段 " + c.getField() + " 不在可查范围";
            }
        }
        for (OrderBy o : query.getOrderBy()) {
            if (!allowed.contains(o.getField())) {
                return "排序字段 " + o.getField() + " 不在可查范围";
            }
        }
        return null;
    }

    /**
     * 条数钳制（未指定给默认值，超过上限压到上限）
     *
     * @param query 查询请求
     * @return 钳制后的查询请求
     */
    public BiQueryRequest clampLimit(BiQueryRequest query) {
        Integer limit = query.getLimit();
        if (limit == null || limit <= 0) {
            limit = DEFAULT_LIMIT;
        } else if (limit > MAX_LIMIT) {
            limit = MAX_LIMIT;
        }
        return new BiQueryRequest(query.getClassName(), query.getSelectFields(), query.getConditions(),
                query.getGroupByFields(), query.getOrderBy(), limit, query.getDateFrom(), query.getDateTo());
    }

    // ==================== 内部 ====================

    /**
     * 元数据全部可查字段（五类基础字段 + 派生指标名）
     */
    private Set<String> allowedFields(BiTableMeta meta) {
        Set<String> fields = new HashSet<>();
        Stream.of(meta.getRequiredConditions(), meta.getWindowFields(), meta.getFilterFields(),
                        meta.getMetricFields(), meta.getTimeFields())
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(FieldMeta::getName)
                .forEach(fields::add);
        if (meta.getDerivedMetrics() != null) {
            meta.getDerivedMetrics().forEach(d -> fields.add(d.getName()));
        }
        return fields;
    }

    /**
     * JSON 数组 → 过滤条件列表
     */
    private List<Condition> parseConditions(JSONArray arr) {
        if (arr == null || arr.isEmpty()) {
            return List.of();
        }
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
        if (arr == null || arr.isEmpty()) {
            return List.of();
        }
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
        if (arr == null || arr.isEmpty()) {
            return List.of();
        }
        return arr.toList(String.class);
    }

    /**
     * 字符串 → 时间（支持日期与日期时间，解析失败返回 null）
     */
    private LocalDateTime parseTime(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDateTimeUtil.parse(text.trim());
        } catch (Exception e) {
            log.warn("BI 查询时间解析失败: {}", text);
            return null;
        }
    }
}