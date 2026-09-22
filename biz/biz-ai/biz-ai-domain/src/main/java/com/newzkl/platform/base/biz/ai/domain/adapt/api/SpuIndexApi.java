package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.List;

/**
 * 商品向量索引端口（商品检索索引的建立与删除）
 *
 * @author KC
 */
public interface SpuIndexApi {

    /**
     * 索引单个商品（生成向量并入索引）
     *
     * @param spuId 商品 ID
     */
    void indexProduct(Long spuId);

    /**
     * 批量索引商品（单个失败不影响其余商品）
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

    /**
     * 刷新商品的 C 端可见开关元数据（不重算向量）
     *
     * @param spuIds 商品 ID 列表
     */
    void refreshClientPayload(List<Long> spuIds);
}