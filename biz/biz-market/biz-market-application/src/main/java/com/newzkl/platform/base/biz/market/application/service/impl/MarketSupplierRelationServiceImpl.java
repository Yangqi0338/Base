package com.newzkl.platform.base.biz.market.application.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.market.application.service.MarketSupplierRelationService;
import com.newzkl.platform.base.biz.market.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.req.market.MarketSupplierBindReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 市场供应商关系应用服务实现
 */
@Service
@RequiredArgsConstructor
public class MarketSupplierRelationServiceImpl implements MarketSupplierRelationService {

    private final MarketDomain marketDomain;
    private final GoodsRelationDomain goodsRelationDomain;
    private final SupplierApi supplierApi;

    @Override
    @DistributedLock(key = "'market:supplier:' + #req.marketId", waitTime = 10, leaseTime = 30)
    @Transactional(rollbackFor = Exception.class)
    public void bind(MarketSupplierBindReq req) {
        marketDomain.queryMarket(req.getMarketId());
        SupplierOutVO supplier = supplierApi.supplier(req.getSupplierId());
        ThrowsException.isNull(supplier, BaseErrorCode.NODATA, "供应商不存在");

        MarketChannelRelationDTO existing = marketDomain.queryMarketSupplier(req.getMarketId());
        if (existing != null) {
            ThrowsException.isTrue(!Objects.equals(existing.getUserId(), req.getSupplierId()),
                    BaseErrorCode.PARAM, "市场已绑定其他供应商");
            return;
        }
        validateExistingGoods(req);

        MarketChannelRelationDTO relation = new MarketChannelRelationDTO();
        relation.setMarketId(req.getMarketId());
        relation.setUserId(req.getSupplierId());
        relation.setUserName(StrUtil.blankToDefault(req.getSupplierName(), supplier.getName()));
        marketDomain.createMarketSupplier(relation);
    }

    private void validateExistingGoods(MarketSupplierBindReq req) {
        GoodsRelationQuery query = new GoodsRelationQuery();
        query.setMarketId(req.getMarketId());
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        List<Long> goodsIds = goodsRelationDomain.queryGoodsRelationListByDTO(query).stream()
                .map(MarketGoodsRelationDTO::getGoodsId)
                .distinct()
                .toList();
        goodsRelationDomain.validateMarketGoodsSupplier(req.getMarketId(), req.getSupplierId(), goodsIds);
    }
}
