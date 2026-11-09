package com.newzkl.platform.base.biz.account.domain.adapt.api;

import jakarta.validation.constraints.NotNull;

/**
 * 门店
 */
public interface StoreApi {

    /**
     * 开通门店
     *
     * @param accountId 渠道商ID
     * @param storeType 门店类型
     * @param storeName 门店名称
     * @param address   门店地址
     * @return 是否成功
     */
    boolean openStore(Long accountId, Long storeType, String storeName, String address);

    /**
     * 查渠道商数字门店基础信息
     *
     * @param channelId 渠道商ID
     * @return 门店名称 + LOGO, 未开店返回 null
     */
    StoreBriefVO storeBriefByChannelId(Long channelId);

    boolean edit(Long id, Long storeType, String storeName, String storeAddress);
}
