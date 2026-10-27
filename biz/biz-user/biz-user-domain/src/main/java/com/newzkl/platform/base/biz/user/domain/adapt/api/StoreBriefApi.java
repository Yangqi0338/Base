package com.newzkl.platform.base.biz.user.domain.adapt.api;

/**
 * 门店出站端口
 *
 * @author KC
 */
public interface StoreBriefApi {

    /**
     * 按渠道商查门店
     *
     * @param channelId 渠道商ID
     * @return 门店基础信息, 无门店返回 null
     */
    StoreBriefVO storeByChannelId(Long channelId);
}