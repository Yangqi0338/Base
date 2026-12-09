package com.newzkl.platform.base.biz.tenant.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.market.facade.MarketRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.MarketExclusiveCreateRpcReq;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantMarketApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Service;

/**
 * 租户专属市场出站端口实现
 *
 * <p>通过 biz-market 的 facade 创建专属市场，不直接依赖 market 的 DAO。</p>
 *
 * @author KC
 */
@Service
public class TenantMarketApiImpl implements TenantMarketApi {

    @RpcReference
    private MarketRelationFacade marketRelationFacade;

    @Override
    public Long createExclusiveMarket(Long tenantId, String marketName, String marketDesc, Long channelId) {
        MarketExclusiveCreateRpcReq req = new MarketExclusiveCreateRpcReq();
        req.setTenantId(tenantId);
        req.setMarketName(marketName);
        req.setMarketDesc(marketDesc);
        req.setChannelId(channelId);
        return marketRelationFacade.createExclusiveMarket(req);
    }
}
