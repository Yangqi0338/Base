package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.Collection;

/**
 * 商品向量索引端口（上架建点与下架摘点）
 *
 * <p>索引口径为平台审核通过且在架的商品，检索侧不再带可见性条件</p>
 * <p>两侧均先判定索引是否已存在：上架只补缺失的点，避免重复消耗 Embedding；
 * 下架只删已存在的点，判定口径为商品级（文本点为商品索引的代表）</p>
 *
 * @author KC
 */
public interface SpuIndexApi {

    /**
     * 批量补齐商品索引（已建索引的商品跳过）
     *
     * <p>单个失败不影响其余商品
     *
     * @param spuIds 商品 ID 集合，单条索引以单元素集合表达
     */
    void indexIfAbsent(Collection<Long> spuIds);

    /**
     * 批量删除商品索引（索引不存在的商品跳过）
     *
     * <p>单个失败不影响其余商品
     *
     * @param spuIds 商品 ID 集合，单条删除以单元素集合表达
     */
    void removeIfExists(Collection<Long> spuIds);
}