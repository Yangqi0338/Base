package com.newzkl.platform.base.biz.ai.domain.agent.support;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * LLM 结构化输出解析支撑（各 Agent 判定 JSON 的公共解析口径）
 *
 * <p>提取失败、解析异常一律返回 null 或空集合，不向上抛异常
 *
 * @author KC
 */
@Slf4j
public final class LlmJsonSupport {

    private LlmJsonSupport() {
    }

    /**
     * 从 AI 回复中提取 JSON 文本（优先 ```json 代码块，退化到裸大括号）
     *
     * @param text AI 原始回复（可为空）
     * @return JSON 文本，未提取到时返回 null
     */
    public static String extractJson(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        int start = text.indexOf("```json");
        if (start >= 0) {
            start = text.indexOf("\n", start) + 1;
            int end = text.indexOf("```", start);
            if (end > start) {
                return text.substring(start, end).trim();
            }
        }
        start = text.indexOf("{");
        if (start >= 0) {
            int end = text.lastIndexOf("}");
            if (end > start) {
                return text.substring(start, end + 1).trim();
            }
        }
        return null;
    }

    /**
     * 提取并解析 JSON 对象（提取失败或解析异常返回 null）
     *
     * @param text AI 原始回复（可为空）
     * @return JSON 对象，不可解析时返回 null
     */
    public static JSONObject parseObj(String text) {
        String json = extractJson(text);
        if (json == null) {
            return null;
        }
        try {
            return JSONUtil.parseObj(json);
        } catch (Exception e) {
            log.warn("LLM JSON 解析失败: {}", json, e);
            return null;
        }
    }

    /**
     * JSON 数组 → 字符串列表
     *
     * @param arr JSON 数组（可为空）
     * @return 字符串列表，空数组与 null 返回空列表
     */
    public static List<String> strList(JSONArray arr) {
        if (arr == null || arr.isEmpty()) {
            return List.of();
        }
        return arr.toList(String.class);
    }

    /**
     * 是否存在有效值（JSON null 与空白文本视为无值）
     *
     * @param obj JSON 对象（可为空）
     * @param key 字段名
     * @return true 表示该字段有非空值
     */
    public static boolean hasValue(JSONObject obj, String key) {
        if (obj == null || !obj.containsKey(key)) {
            return false;
        }
        Object value = obj.get(key);
        return value != null && !String.valueOf(value).isBlank();
    }

    /**
     * null 安全字符串（空值转占位横杠）
     *
     * @param val 原始值（可为空）
     * @return 文本形式，null 返回横杠占位
     */
    public static String str(Object val) {
        return val != null ? String.valueOf(val) : "-";
    }
}