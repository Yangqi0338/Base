package com.newzkl.platform.base.biz.ai.domain.agent.support;

import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 检索结果后置处理支撑（同一商品多向量点按商品去重后截断）
 *
 * <p>单个商品同时存在文本点与图片点，直接取候选会占用多个展示位，
 * 因此按商品归并保留最高分命中后再截断</p>
 *
 * @author KC
 */
public final class RetrievalSupport {

    private RetrievalSupport() {
    }

    /**
     * 按商品去重（同商品保留最高分命中，再按分数降序截断）
     *
     * @param results 检索结果（可为空）
     * @param limit   保留条数
     * @return 去重并排序后的结果，空输入返回空列表
     */
    public static List<VectorStoreGateway.VectorSearchResult> dedupBySpu(
            List<VectorStoreGateway.VectorSearchResult> results, int limit) {
        if (results == null || results.isEmpty() || limit <= 0) {
            return List.of();
        }
        Map<String, VectorStoreGateway.VectorSearchResult> bestPerSpu = new LinkedHashMap<>();
        for (VectorStoreGateway.VectorSearchResult result : results) {
            bestPerSpu.merge(spuKey(result), result,
                    (exist, candidate) -> exist.score() >= candidate.score() ? exist : candidate);
        }
        return bestPerSpu.values().stream()
                .sorted(Comparator.comparingDouble(VectorStoreGateway.VectorSearchResult::score).reversed())
                .limit(limit)
                .toList();
    }

    /**
     * 命中结果的商品 ID（统一转数值：同一数值在不同写入路径下可能落地为数字或字符串）
     *
     * @param result 检索结果
     * @return 商品 ID，缺失或无法解析返回 null
     */
    public static Long spuIdOf(VectorStoreGateway.VectorSearchResult result) {
        Object spuId = result.metadata().get("spuId");
        if (spuId instanceof Number number) {
            return number.longValue();
        }
        if (spuId == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(spuId));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 商品去重键（商品标识缺失时退化为结果自身标识）
     *
     * @param result 检索结果
     * @return 去重键
     */
    private static String spuKey(VectorStoreGateway.VectorSearchResult result) {
        Long spuId = spuIdOf(result);
        return spuId != null ? String.valueOf(spuId) : result.id();
    }
}