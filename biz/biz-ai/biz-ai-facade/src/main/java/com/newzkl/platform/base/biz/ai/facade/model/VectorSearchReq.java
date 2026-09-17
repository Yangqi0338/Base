package com.newzkl.platform.base.biz.ai.facade.model;

import java.util.Map;

/**
 * 向量检索请求（facade 层，跨域调用用）
 *
 * @param collection 向量集合名（spu_posts / user_think_posts）
 * @param queryText  查询文本（自然语言）
 * @param topK       返回数量
 * @param filter     可选过滤条件（如 categoryId=xxx）
 * @author KC
 */
public record VectorSearchReq(
        String collection,
        String queryText,
        int topK,
        Map<String, Object> filter
) {
}
