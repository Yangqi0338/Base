package com.newzkl.platform.base.biz.market.application.service;

import com.newzkl.platform.base.biz.market.application.service.impl.MarketGoodsServiceImpl;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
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

class MarketGoodsServiceImplTest {

    private static final Long MARKET_ID = 10L;
    private static final Long GOODS_ID = 30L;

    private GoodsRelationDomain goodsRelationDomain;
    private MarketDomain marketDomain;
    private MarketGoodsServiceImpl service;

    @BeforeEach
    void setUp() {
        goodsRelationDomain = mock(GoodsRelationDomain.class);
        marketDomain = mock(MarketDomain.class);
        service = new MarketGoodsServiceImpl(goodsRelationDomain, marketDomain);
    }

    @Test
    void supplierValidationFailureStopsSaveAndCount() {
        doThrow(new BusinessException(BaseErrorCode.PARAM, "商品不属于市场供应商"))
                .when(goodsRelationDomain).validateMarketGoodsSupplier(MARKET_ID, null, List.of(GOODS_ID));

        assertThrows(BusinessException.class, () -> service.saveMarketGoodsRelation(request()));

        verify(goodsRelationDomain, never()).saveGoodsRelation(any());
        verify(marketDomain, never()).alterMarketData(any());
    }

    @Test
    void goodsAreValidatedBeforeNormalSave() {
        when(goodsRelationDomain.saveGoodsRelation(any())).thenReturn(List.of(GOODS_ID));

        service.saveMarketGoodsRelation(request());

        verify(goodsRelationDomain).validateMarketGoodsSupplier(MARKET_ID, null, List.of(GOODS_ID));
        ArgumentCaptor<UpdateMarketDataReq> captor = ArgumentCaptor.forClass(UpdateMarketDataReq.class);
        verify(marketDomain).alterMarketData(captor.capture());
        assertEquals(MarketEnum.NumType.GOODS_NUM, captor.getValue().getType());
        assertEquals(1, captor.getValue().getAlterNum());
    }

    @Test
    void saveFlowDelegatesOptionalSupplierRuleAndKeepsExistingBehavior() {
        when(goodsRelationDomain.saveGoodsRelation(any())).thenReturn(List.of(GOODS_ID));

        service.saveMarketGoodsRelation(request());

        verify(goodsRelationDomain).validateMarketGoodsSupplier(MARKET_ID, null, List.of(GOODS_ID));
        verify(marketDomain).alterMarketData(any());
    }

    private SaveGoodsRelationReq request() {
        SaveGoodsRelationReq req = new SaveGoodsRelationReq();
        req.setMarketId(MARKET_ID);
        req.setGoodsIds(List.of(GOODS_ID));
        return req;
    }
}
