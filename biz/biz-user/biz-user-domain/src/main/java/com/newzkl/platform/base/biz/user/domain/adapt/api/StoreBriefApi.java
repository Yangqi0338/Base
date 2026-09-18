package com.newzkl.platform.base.biz.user.domain.adapt.api;

/**
 * 门店出站端口(biz-user → biz-store)
 *
 * <p>按 biz 间调用规范: 端口落 domain {@code adapt/api}, 实现落 infrastructure
 * {@code adapt/api} 以 {@code @RpcReference} 调对端 {@code StoreFacade},
 * 单体 ↔ 微服务可切换</p>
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