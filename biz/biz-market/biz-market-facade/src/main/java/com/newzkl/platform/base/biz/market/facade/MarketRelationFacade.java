package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.MarketChannelBindRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.MarketExclusiveCreateRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.MarketSpuPublishRpcReq;

/**
 * 市场关系对外契约
 */
public interface MarketRelationFacade {

    /**
     * 将渠道商绑定到供应商当前关联的全部市场
     *
     * @param req 渠道商与供应商入参
     */
    void bindChannelToSupplierMarkets(MarketChannelBindRpcReq req);

    /**
     * 创建租户专属市场并绑定渠道平台账号
     *
     * @param req 创建请求
     * @return 市场 ID
     */
    Long createExclusiveMarket(MarketExclusiveCreateRpcReq req);

    /**
     * 将 SPU 发布到租户专属市场
     *
     * @param req 发布请求
     */
    void publishSpuToExclusiveMarket(MarketSpuPublishRpcReq req);
}
