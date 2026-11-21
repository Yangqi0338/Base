package com.newzkl.platform.base.biz.account.domain.adapt.api;

/**
 * 市场关系出站端口
 */
public interface MarketApi {

    /**
     * 渠道商一次性继承供应商当前全部市场
     *
     * @param channelId 渠道商账号ID
     * @param supplierId 供应商账号ID
     */
    void bindSupplierMarkets(Long channelId, Long supplierId);
}
