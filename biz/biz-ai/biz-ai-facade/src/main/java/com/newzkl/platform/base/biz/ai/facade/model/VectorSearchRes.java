package com.newzkl.platform.base.biz.ai.facade.model;

import java.util.Map;

/**
 * 向量检索结果（facade 层，跨域调用用）
 *
 * @param id       文档 ID（如 spuId）
 * @param score    相似度分数
 * @param metadata 元数据（spuName/price/categoryId 等）
 * @author KC
 */
public record VectorSearchRes(
        String id,
        double score,
        Map<String, Object> metadata
) {
}
