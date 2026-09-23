package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.List;

/**
 * 商品向量索引端口（商品检索索引的建立与删除）
 *
 * <p>索引口径为平台审核通过且在架的商品，商品下架即摘点，检索侧不再带可见性条件</p>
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
     * 批量删除商品索引（单个失败不影响其余商品）
     *
     * @param spuIds 商品 ID 列表
     */
    void removeProducts(List<Long> spuIds);
}