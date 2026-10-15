package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 按 SKU 查铺货明细入参
 *
 * @author KC
 */
@Data
public class StoreGoodsSkuRpcQuery implements Serializable {

    /**
     * 渠道商ID
     *
     * @ext 与 skuId 任一为空返回 null
     */
    private Long channelId;

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * 按渠道商、门店与 skuId 构造
     *
     * @param channelId 渠道商ID
     * @param storeId 门店ID
     * @param skuId SKU ID
     * @return 查询入参
     */
    public static StoreGoodsSkuRpcQuery of(Long channelId, Long storeId, Long skuId) {
        StoreGoodsSkuRpcQuery query = new StoreGoodsSkuRpcQuery();
        query.setChannelId(channelId);
        query.setStoreId(storeId);
        query.setSkuId(skuId);
        return query;
    }
}
