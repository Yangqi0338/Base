package com.newzkl.platform.base.biz.ai.domain.index;

import java.util.List;

/**
 * 商品索引 Domain（Embedding + 向量存储）
 *
 * @author KC
 */
public interface ProductIndexDomain {

    /**
     * 索引单个商品（Embedding + 入 Qdrant）
     *
     * @param spuId 商品 ID
     */
    void indexProduct(Long spuId);

    /**
     * 批量索引商品
     *
     * @param spuIds 商品 ID 列表
     */
    void indexProducts(List<Long> spuIds);

    /**
     * 删除商品索引
     *
     * @param spuId 商品 ID
     */
    void removeProduct(Long spuId);
}