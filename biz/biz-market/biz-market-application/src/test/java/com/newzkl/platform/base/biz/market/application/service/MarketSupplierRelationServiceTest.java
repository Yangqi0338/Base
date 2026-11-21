package com.newzkl.platform.base.biz.market.application.service;

import com.newzkl.platform.base.biz.market.application.service.impl.MarketSupplierRelationServiceImpl;
import com.newzkl.platform.base.biz.market.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.req.market.MarketSupplierBindReq;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MarketSupplierRelationServiceTest {

    private static final Long MARKET_ID = 10L;
    private static final Long SUPPLIER_ID = 20L;
    private static final Long GOODS_ID = 30L;

    private MarketDomain marketDomain;
    private GoodsRelationDomain goodsRelationDomain;
    private SupplierApi supplierApi;
    private MarketSupplierRelationService service;

    @BeforeEach
    void setUp() {
        marketDomain = mock(MarketDomain.class);
        goodsRelationDomain = mock(GoodsRelationDomain.class);
        supplierApi = mock(SupplierApi.class);
        service = new MarketSupplierRelationServiceImpl(marketDomain, goodsRelationDomain, supplierApi);
        when(marketDomain.queryMarket(MARKET_ID)).thenReturn(new MarketRes());
        SupplierOutVO supplier = new SupplierOutVO();
        supplier.setId(SUPPLIER_ID);
        supplier.setName("供应商甲");
        when(supplierApi.supplier(SUPPLIER_ID)).thenReturn(supplier);
        when(goodsRelationDomain.queryGoodsRelationListByDTO(any())).thenReturn(List.of());
    }

    @Test
    void firstBindCreatesSupplierRelationWithoutIncreasingChannelCount() {
        service.bind(request());

        ArgumentCaptor<MarketChannelRelationDTO> captor = ArgumentCaptor.forClass(MarketChannelRelationDTO.class);
        verify(marketDomain).createMarketSupplier(captor.capture());
        assertEquals(MARKET_ID, captor.getValue().getMarketId());
        assertEquals(SUPPLIER_ID, captor.getValue().getUserId());
        assertEquals("供应商甲", captor.getValue().getUserName());
        verify(marketDomain, never()).alterMarketData(any());
    }

    @Test
    void repeatedSameSupplierDoesNotCreateDuplicateRelation() {
        when(marketDomain.queryMarketSupplier(MARKET_ID)).thenReturn(relation(SUPPLIER_ID));

        service.bind(request());

        verify(marketDomain).queryMarketSupplier(MARKET_ID);
        verify(marketDomain, never()).createMarketSupplier(any());
    }

    @Test
    void differentSupplierIsRejectedWithoutReplacingCurrentRelation() {
        when(marketDomain.queryMarketSupplier(MARKET_ID)).thenReturn(relation(99L));

        assertThrows(BusinessException.class, () -> service.bind(request()));

        verify(marketDomain, never()).createMarketSupplier(any());
    }

    @Test
    void missingSupplierIsRejected() {
        when(supplierApi.supplier(SUPPLIER_ID)).thenReturn(null);

        assertThrows(BusinessException.class, () -> service.bind(request()));

        verify(marketDomain, never()).createMarketSupplier(any());
    }

    @Test
    void existingGoodsFromAnotherSupplierRejectBinding() {
        MarketGoodsRelationDTO goodsRelation = new MarketGoodsRelationDTO();
        goodsRelation.setGoodsId(GOODS_ID);
        goodsRelation.setMarketId(MARKET_ID);
        goodsRelation.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        when(goodsRelationDomain.queryGoodsRelationListByDTO(any())).thenReturn(List.of(goodsRelation));
        doThrow(new BusinessException(BaseErrorCode.PARAM, "商品不属于市场供应商"))
                .when(goodsRelationDomain).validateMarketGoodsSupplier(MARKET_ID, SUPPLIER_ID, List.of(GOODS_ID));

        assertThrows(BusinessException.class, () -> service.bind(request()));

        verify(marketDomain, never()).createMarketSupplier(any());
    }

    private MarketSupplierBindReq request() {
        MarketSupplierBindReq req = new MarketSupplierBindReq();
        req.setMarketId(MARKET_ID);
        req.setSupplierId(SUPPLIER_ID);
        return req;
    }

    private MarketChannelRelationDTO relation(Long supplierId) {
        MarketChannelRelationDTO relation = new MarketChannelRelationDTO();
        relation.setMarketId(MARKET_ID);
        relation.setUserId(supplierId);
        return relation;
    }
}
