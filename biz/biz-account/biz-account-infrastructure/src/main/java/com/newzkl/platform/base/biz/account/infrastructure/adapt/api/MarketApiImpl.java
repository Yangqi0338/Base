package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.market.facade.MarketRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.MarketChannelBindRpcReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * 渠道商市场关系适配器
 */
@Component("accountMarketApi")
public class MarketApiImpl implements MarketApi {

    @RpcReference
    private MarketRelationFacade marketRelationFacade;

    @Override
    public void bindChannelToSupplierMarkets(Long channelId, Long supplierId) {
        MarketChannelBindRpcReq req = new MarketChannelBindRpcReq();
        req.setChannelId(channelId);
        req.setSupplierId(supplierId);
        marketRelationFacade.bindChannelToSupplierMarkets(req);
    }
}
