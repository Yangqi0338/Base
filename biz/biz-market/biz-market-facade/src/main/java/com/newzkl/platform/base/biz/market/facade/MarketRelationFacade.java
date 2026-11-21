package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.MarketChannelBindRpcReq;

/**
 * 市场关系对外契约
 */
public interface MarketRelationFacade {

    /**
     * 渠道商一次性继承供应商当前全部市场
     *
     * @param req 渠道商与供应商入参
     */
    void bindSupplierMarkets(MarketChannelBindRpcReq req);
}
