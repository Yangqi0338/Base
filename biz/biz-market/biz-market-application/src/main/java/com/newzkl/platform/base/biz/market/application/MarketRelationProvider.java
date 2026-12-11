package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.application.service.MarketRelationService;
import com.newzkl.platform.base.biz.market.facade.MarketRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.MarketChannelBindRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.MarketExclusiveCreateRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.MarketSpuPublishRpcReq;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 市场关系领域契约实现
 */
@Service
@RequiredArgsConstructor
public class MarketRelationProvider implements MarketRelationFacade {

    private final MarketRelationService marketRelationService;

    @Override
    public void bindChannelToSupplierMarkets(MarketChannelBindRpcReq req) {
        marketRelationService.bindChannelToSupplierMarkets(req.getChannelId(), req.getSupplierId());
    }

    @Override
    public Long createExclusiveMarket(MarketExclusiveCreateRpcReq req) {
        MarketDTO market = new MarketDTO();
        market.setTenantId(req.getTenantId());
        market.setMarketName(req.getMarketName());
        market.setMarketDesc(req.getMarketDesc());
        return marketRelationService.createExclusiveMarket(market, req.getChannelId());
    }

    @Override
    public void publishSpuToExclusiveMarket(MarketSpuPublishRpcReq req) {
        marketRelationService.publishSpuToExclusiveMarket(req.getChannelId(), req.getSpuId());
    }
}
