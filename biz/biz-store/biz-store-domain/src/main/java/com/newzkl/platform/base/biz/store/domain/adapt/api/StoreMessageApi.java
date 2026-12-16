package com.newzkl.platform.base.biz.store.domain.adapt.api;

/**
 * 门店消息出站端口
 */
public interface StoreMessageApi {

    /**
     * 发布门店开业事件
     *
     * @param storeId 门店主键
     * @param channelId 门店所属渠道商账号
     */
    void publishStoreOpened(Long storeId, Long channelId);
}
