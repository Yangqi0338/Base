package com.newzkl.platform.base.biz.store.application;

import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * 渠道商 SPU 销量汇总查询测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("渠道商 SPU 销量汇总")
class StoreGoodsProviderSpuSellNumTest {

    @Mock
    private StoreGoodsDomain storeGoodsDomain;
    @Mock
    private StoreGoodsRepository storeGoodsRepository;
    @Mock
    private GoodsApi goodsApi;

    @Test
    @DisplayName("按渠道商汇总店铺行销量")
    void queryChannelSpuSellNum_shouldDelegateToDomain() {
        ChannelGoodsRpcQuery query = ChannelGoodsRpcQuery.of(7L, List.of(1L, 2L));
        when(storeGoodsDomain.channelSpuSellNum(7L, List.of(1L, 2L))).thenReturn(Map.of(1L, 3));

        Map<Long, Integer> result = new StoreGoodsProvider(storeGoodsDomain, storeGoodsRepository, goodsApi)
                .queryChannelSpuSellNum(query);

        assertEquals(Map.of(1L, 3), result);
    }
}
