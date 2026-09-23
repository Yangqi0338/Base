package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.Collection;

/**
 * 商品向量索引端口（商品检索索引的建立与删除）
 *
 * <p>索引口径为平台审核通过且在架的商品，商品下架即摘点，检索侧不再带可见性条件</p>
 *
 * @author KC
 */
public interface SpuIndexApi {

    /**
     * 批量索引商品（单个失败不影响其余商品）
     *
     * @param spuIds 商品 ID 集合，单条索引以单元素集合表达
     */
    void indexProducts(Collection<Long> spuIds);

    /**
     * 批量删除商品索引（单个失败不影响其余商品）
     *
     * @param spuIds 商品 ID 集合，单条删除以单元素集合表达
     */
    void removeProducts(Collection<Long> spuIds);
}
