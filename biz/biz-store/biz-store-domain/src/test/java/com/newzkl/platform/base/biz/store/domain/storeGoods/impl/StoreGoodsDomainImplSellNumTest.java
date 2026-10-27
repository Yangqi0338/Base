package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 铺货销量累加测试
 *
 * <p>支付成功事件须同时累加 SPU 铺货行(data_type=0, 按 storeId+spuId)与
 * SKU 铺货行(data_type=1, 按 storeId+skuId)</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("铺货销量累加")
class StoreGoodsDomainImplSellNumTest {

    @Mock
    private StoreGoodsRepository storeGoodsRepository;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private MarketApi marketApi;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private GoodsSeatApi goodsSeatApi;
    @Mock
    private UserCollectionApi userCollectionApi;
    @Mock
    private ObjectProvider<GoodsSalesProvider> goodsSalesProvider;

    private StoreGoodsDomainImpl storeGoodsDomain;

    @BeforeEach
    void setUp() {
        storeGoodsDomain = new StoreGoodsDomainImpl(storeGoodsRepository, goodsApi, marketApi, channelApi,
                goodsSeatApi, userCollectionApi, goodsSalesProvider);
    }

    @Test
    @DisplayName("按门店与 SPU 聚合后累加 SPU 铺货行")
    void increaseSellNum_shouldAggregateSpuRows() {
        storeGoodsDomain.increaseSellNum(items());

        verify(storeGoodsRepository).increaseSellNum(7L, 1L, 15);
        verify(storeGoodsRepository).increaseSellNum(8L, 1L, 4);
        verify(storeGoodsRepository, never()).increaseSellNum(isNull(), any(), anyInt());
        verify(storeGoodsRepository, never()).increaseSellNum(any(), isNull(), anyInt());
    }

    @Test
    @DisplayName("按门店与 SKU 聚合后累加 SKU 铺货行")
    void increaseSellNum_shouldAggregateSkuRows() {
        storeGoodsDomain.increaseSellNum(items());

        verify(storeGoodsRepository).increaseSkuSellNum(7L, 11L, 12);
        verify(storeGoodsRepository).increaseSkuSellNum(8L, 11L, 4);
        verify(storeGoodsRepository).increaseSkuSellNum(7L, 12L, 5);
        verify(storeGoodsRepository, never()).increaseSkuSellNum(isNull(), any(), anyInt());
        verify(storeGoodsRepository, never()).increaseSkuSellNum(any(), isNull(), anyInt());
    }

    @Test
    @DisplayName("空商品行不调用仓库")
    void increaseSellNum_shouldDoNothingWhenItemsEmpty() {
        storeGoodsDomain.increaseSellNum(new ArrayList<>());

        verify(storeGoodsRepository, never()).increaseSellNum(any(), any(), anyInt());
        verify(storeGoodsRepository, never()).increaseSkuSellNum(any(), any(), anyInt());
    }

    private List<SkuOrderMessageVO> items() {
        List<SkuOrderMessageVO> items = new ArrayList<>();
        items.add(item(7L, 1L, 11L, 2));
        items.add(item(7L, 1L, 11L, 1));
        items.add(item(8L, 1L, 11L, 4));
        items.add(item(7L, 1L, 12L, 5));
        items.add(item(null, 1L, 11L, 9));
        items.add(item(7L, null, 11L, 9));
        items.add(item(7L, 1L, null, 7));
        items.add(item(7L, 1L, 11L, 0));
        return items;
    }

    private SkuOrderMessageVO item(Long storeId, Long spuId, Long skuId, Integer count) {
        SkuOrderMessageVO item = new SkuOrderMessageVO();
        item.setStoreId(storeId);
        item.setSpuId(spuId);
        item.setSkuId(skuId);
        item.setCount(count);
        return item;
    }
}
