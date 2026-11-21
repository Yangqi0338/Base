package com.newzkl.platform.base.biz.market.domain.relation.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoodsRelationDomainImplSupplierScopeTest {

    private static final Long MARKET_ID = 10L;
    private static final Long SUPPLIER_ID = 20L;
    private static final Long GOODS_ID = 30L;

    private MarketDomain marketDomain;
    private GoodsApi goodsApi;
    private GoodsRelationDomainImpl domain;

    @BeforeEach
    void setUp() {
        marketDomain = mock(MarketDomain.class);
        goodsApi = mock(GoodsApi.class);
        domain = new GoodsRelationDomainImpl(mock(GoodsRelationRepository.class), marketDomain,
                mock(StoreGoodsApi.class), mock(FinanceApi.class), goodsApi);
    }

    @Test
    void boundMarketRejectsGoodsFromAnotherSupplier() {
        when(marketDomain.queryMarketSupplier(MARKET_ID)).thenReturn(supplierRelation());
        when(goodsApi.spuListByIds(List.of(GOODS_ID))).thenReturn(List.of(goods(99L)));

        assertThrows(BusinessException.class,
                () -> domain.validateMarketGoodsSupplier(MARKET_ID, null, List.of(GOODS_ID)));
    }

    @Test
    void boundMarketChecksOwnershipBeforeAcceptingGoods() {
        when(marketDomain.queryMarketSupplier(MARKET_ID)).thenReturn(supplierRelation());
        when(goodsApi.spuListByIds(List.of(GOODS_ID))).thenReturn(List.of(goods(SUPPLIER_ID)));

        domain.validateMarketGoodsSupplier(MARKET_ID, null, List.of(GOODS_ID));

        verify(goodsApi).spuListByIds(List.of(GOODS_ID));
    }

    @Test
    void unboundMarketSkipsGoodsOwnershipLookup() {
        when(marketDomain.queryMarketSupplier(MARKET_ID)).thenReturn(null);

        domain.validateMarketGoodsSupplier(MARKET_ID, null, List.of(GOODS_ID));

        verify(marketDomain).queryMarketSupplier(MARKET_ID);
        verify(goodsApi, never()).spuListByIds(List.of(GOODS_ID));
    }

    @Test
    void explicitSupplierIsValidatedBeforeMarketRelationExists() {
        when(goodsApi.spuListByIds(List.of(GOODS_ID))).thenReturn(List.of(goods(99L)));

        assertThrows(BusinessException.class,
                () -> domain.validateMarketGoodsSupplier(MARKET_ID, SUPPLIER_ID, List.of(GOODS_ID)));

        verify(marketDomain, never()).queryMarketSupplier(MARKET_ID);
    }

    private MarketChannelRelationDTO supplierRelation() {
        MarketChannelRelationDTO relation = new MarketChannelRelationDTO();
        relation.setMarketId(MARKET_ID);
        relation.setUserId(SUPPLIER_ID);
        return relation;
    }

    private ApiSpuVO goods(Long accountId) {
        ApiSpuVO goods = new ApiSpuVO();
        goods.setId(GOODS_ID);
        goods.setAccountId(accountId);
        return goods;
    }
}
