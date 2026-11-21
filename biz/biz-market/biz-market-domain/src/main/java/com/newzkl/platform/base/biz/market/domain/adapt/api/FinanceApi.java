package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;

/**
 * 财务配置出站端口（market 域调用 finance 域）
 *
 * <p>市场域不直连 finance 域实现, 只依赖本端口; 实现落在 {@code biz-market-infrastructure},
 * 内部经 finance 域 {@code AccountConfigFacade} 契约取数。</p>
 *
 * @author KC
 */
public interface FinanceApi {

    /**
     * 查询渠道商选品范围配置
     *
     * @param channelId 渠道商ID
     * @return 选品范围: 1=全平台商品, 2=绑定的市场商品; 未配置返回 1
     */
    ChannelEnum.PalletScope getPalletScope(Long channelId);

    /**
     * 更新渠道商选品范围，不改变服务费配置
     *
     * @param channelId 渠道商账号ID
     * @param palletScope 选品范围
     */
    void savePalletScope(Long channelId, ChannelEnum.PalletScope palletScope);
}
