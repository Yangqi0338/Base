package com.newzkl.platform.base.biz.tenant.domain.adapt.api;

/**
 * 租户专属市场出站端口
 *
 * <p>租户域只通过本端口创建专属市场并绑定渠道，不直接依赖 biz-market。</p>
 *
 * @author KC
 */
public interface TenantMarketApi {

    /**
     * 创建租户专属市场并绑定渠道平台账号
     *
     * @param tenantId   租户 ID
     * @param marketName 市场名称
     * @param marketDesc 市场描述
     * @param channelId  渠道平台账号 ID
     * @return 市场 ID
     */
    Long createExclusiveMarket(Long tenantId, String marketName, String marketDesc, Long channelId);
}
