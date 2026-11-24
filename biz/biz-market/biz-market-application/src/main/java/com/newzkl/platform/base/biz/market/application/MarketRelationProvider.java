package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.application.service.MarketRelationService;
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

    private final MarketRelationService marketRelationService;

    @Override
    public void bindSupplierMarkets(MarketChannelBindRpcReq req) {
        marketRelationService.bindSupplierMarkets(req.getChannelId(), req.getSupplierId());
    }
}
