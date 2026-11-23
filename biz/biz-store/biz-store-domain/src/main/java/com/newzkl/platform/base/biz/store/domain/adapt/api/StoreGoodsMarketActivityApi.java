package com.newzkl.platform.base.biz.store.domain.adapt.api;


import java.time.LocalDateTime;

/**
 * 市场渠道选品活动出站端口
 */
public interface StoreGoodsMarketActivityApi {

    /**
     * 通知市场来源商品上架
     *
     * @param storeGoodsId 渠道选品记录 ID
     * @param marketId 选品所属市场 ID
     * @param occurredAt 实际上架时间
     */
    void listed(Long storeGoodsId, Long marketId, LocalDateTime occurredAt);
}
