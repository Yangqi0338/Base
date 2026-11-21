package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.application.service.MarketChannelRelationService;
import com.newzkl.platform.base.biz.market.facade.MarketRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.MarketChannelBindRpcReq;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 市场关系对外契约实现
 */
@Service
@RequiredArgsConstructor
public class MarketRelationProvider implements MarketRelationFacade {

    private final MarketChannelRelationService marketChannelRelationService;

    @Override
    public void bindSupplierMarkets(MarketChannelBindRpcReq req) {
        marketChannelRelationService.bindSupplierMarkets(req.getChannelId(), req.getSupplierId());
    }
}
