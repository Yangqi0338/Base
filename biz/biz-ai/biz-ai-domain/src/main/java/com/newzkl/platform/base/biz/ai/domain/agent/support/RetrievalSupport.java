package com.newzkl.platform.base.biz.ai.domain.agent.support;

import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;

/**
 * 检索结果支撑（命中结果的业务标识提取）
 *
 * @author KC
 */
public final class RetrievalSupport {

    private RetrievalSupport() {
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
}
