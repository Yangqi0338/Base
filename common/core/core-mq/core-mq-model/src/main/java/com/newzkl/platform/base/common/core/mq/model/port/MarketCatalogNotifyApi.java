package com.newzkl.platform.base.common.core.mq.model.port;

import java.util.List;

/**
 * 市场目录变更通知
 */
public interface MarketCatalogNotifyApi {

    /**
     * 通知市场商品关系的实际变更
     *
     * @param marketId 市场 ID
     * @param addedSpuIds 新增商品 ID 列表
     * @param removedSpuIds 移除商品 ID 列表
     */
    void goodsChanged(Long marketId, List<Long> addedSpuIds, List<Long> removedSpuIds);

    /**
     * 通知市场供应商关系的实际变更
     *
     * @param marketId 市场 ID
     * @param addedSupplierIds 新增供应商账号 ID 列表
     * @param removedSupplierIds 解绑供应商账号 ID 列表
     */
    void suppliersChanged(Long marketId, List<Long> addedSupplierIds, List<Long> removedSupplierIds);
}
