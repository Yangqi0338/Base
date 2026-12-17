package com.newzkl.platform.base.biz.store.application;

import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsZeroProfitRpcReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class StoreGoodsZeroProfitProviderTest {
    @Mock
    private StoreGoodsDomain domain;
    @InjectMocks
    private StoreGoodsProvider provider;

    @Test
    void forwardsVoucherLookupWithoutChangingOrdinarySelection() {
        when(domain.purchaseVoucherSpuIds(31L, List.of(71L))).thenReturn(List.of(71L));
        assertEquals(List.of(71L), provider.purchaseVoucherSpuIds(ChannelGoodsRpcQuery.of(31L, List.of(71L))));
        verify(domain).purchaseVoucherSpuIds(31L, List.of(71L));
        verifyNoMoreInteractions(domain);
    }

    @Test
    void forwardsOwnAndAuthorizedPurchasePrices() {
        StoreGoodsZeroProfitRpcReq req = new StoreGoodsZeroProfitRpcReq();
        req.setChannelId(31L);
        req.setSpuId(71L);
        provider.createZeroProfitStoreGoods(req);
        verify(domain).goodsDistributionZeroProfit(31L, 71L, null, null);

        req.setPurchasePrice(Money.of("9.80"));
        provider.createZeroProfitStoreGoods(req);
        verify(domain).goodsDistributionZeroProfit(31L, 71L, Money.of("9.80"), null);

        Map<Long, Money> prices = Map.of(11L, Money.of("9.20"), 12L, Money.of("10.80"));
        req.setSkuPurchasePrices(prices);
        provider.createZeroProfitStoreGoods(req);
        verify(domain).goodsDistributionZeroProfit(31L, 71L, Money.of("9.80"), prices);
        verifyNoMoreInteractions(domain);
    }
}
