package com.newzkl.platform.base.biz.market.application.service.impl;

import com.newzkl.platform.base.biz.market.application.service.MarketSupplierRelationService;
import com.newzkl.platform.base.biz.market.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.req.market.MarketSupplierBindReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.common.core.mq.model.port.MarketCatalogNotifyApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 市场供应商关系应用服务实现
 */
@Service
@RequiredArgsConstructor
public class MarketSupplierRelationServiceImpl implements MarketSupplierRelationService {

    private final MarketDomain marketDomain;
    private final SupplierApi supplierApi;
    private final MarketCatalogNotifyApi marketCatalogNotifyApi;

    @Override
    @DistributedLock(key = "'market:supplier:' + #req.marketId", waitTime = 10, leaseTime = 30)
    @Transactional(rollbackFor = Exception.class)
    public void bind(MarketSupplierBindReq req) {
        Long marketId = req.getMarketId();
        marketDomain.queryMarket(marketId);
        List<Long> supplierIds = req.getSupplierIds().stream().distinct().toList();
        Set<Long> targetIds = Set.copyOf(supplierIds);
        Set<Long> currentIds = marketDomain.queryMarketSuppliers(marketId).stream()
                .map(MarketChannelRelationDTO::getUserId)
                .collect(Collectors.toSet());
        List<MarketChannelRelationDTO> additions = supplierIds.stream()
                .map(supplierId -> newRelation(marketId, supplierId))
                .filter(relation -> !currentIds.contains(relation.getUserId()))
                .toList();
        List<Long> removedIds = currentIds.stream()
                .filter(supplierId -> !targetIds.contains(supplierId))
                .toList();

        if (!removedIds.isEmpty()) {
            marketDomain.removeMarketSuppliers(marketId, removedIds);
        }
        additions.forEach(marketDomain::createMarketSupplier);
        if (!additions.isEmpty() || !removedIds.isEmpty()) {
            marketCatalogNotifyApi.suppliersChanged(marketId,
                    additions.stream().map(MarketChannelRelationDTO::getUserId).toList(), removedIds);
        }
    }

    private MarketChannelRelationDTO newRelation(Long marketId, Long supplierId) {
        SupplierOutVO supplier = supplierApi.supplier(supplierId);
        ThrowsException.isNull(supplier, BaseErrorCode.NODATA, "供应商不存在");
        MarketChannelRelationDTO relation = new MarketChannelRelationDTO();
        relation.setMarketId(marketId);
        relation.setUserId(supplierId);
        relation.setUserName(supplier.getName());
        return relation;
    }
}
