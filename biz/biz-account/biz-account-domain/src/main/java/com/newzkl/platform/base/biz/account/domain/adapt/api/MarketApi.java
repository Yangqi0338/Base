package com.newzkl.platform.base.biz.account.domain.adapt.api;

/**
 * 渠道商市场关系出站端口
 */
public interface MarketApi {

    /**
     * 让渠道商继承来源供应商当前关联的市场
     *
     * @param channelId 渠道商账号 ID
     * @param supplierId 来源供应商账号 ID
     */
    void bindChannelToSupplierMarkets(Long channelId, Long supplierId);
}
