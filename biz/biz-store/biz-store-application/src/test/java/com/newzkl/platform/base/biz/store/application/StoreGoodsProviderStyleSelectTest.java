package com.newzkl.platform.base.biz.store.application;

import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 样式选品对外服务测试
 *
 * <p>锁定: 样式选品走无视范围入口, 且 SPU 映射按渠道商+铺货记录ID委托领域</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("样式选品对外服务")
class StoreGoodsProviderStyleSelectTest {

    /** 渠道商账号ID */
    private static final Long CHANNEL_ID = 2001L;
    /** SPU ID */
    private static final Long SPU_ID = 9001L;

    @Mock
    private StoreGoodsDomain storeGoodsDomain;

    @InjectMocks
    private StoreGoodsProvider storeGoodsProvider;

    @Test
    @DisplayName("样式选品: 去重后逐SPU走无视范围入口")
    void shouldSelectDistinctSpuIgnoringScope() {
        storeGoodsProvider.selectStyleGoods(ChannelGoodsRpcQuery.of(CHANNEL_ID, List.of(SPU_ID, SPU_ID, 9002L)));

        verify(storeGoodsDomain).goodsDistributionIgnoreScope(CHANNEL_ID, SPU_ID);
        verify(storeGoodsDomain).goodsDistributionIgnoreScope(CHANNEL_ID, 9002L);
        verify(storeGoodsDomain, never()).goodsDistribution(any(), any());
    }

    @Test
    @DisplayName("样式选品: 空SPU集合不触发铺货")
    void shouldSkipEmptySpuList() {
        storeGoodsProvider.selectStyleGoods(ChannelGoodsRpcQuery.of(CHANNEL_ID, List.of()));

        verify(storeGoodsDomain, never()).goodsDistributionIgnoreScope(any(), any());
    }

    @Test
    @DisplayName("SPU映射: 按渠道商+铺货记录ID委托领域")
    void shouldDelegateSpuIdResolution() {
        when(storeGoodsDomain.querySpuIdsByGoodsIds(CHANNEL_ID, List.of(11L, 12L)))
                .thenReturn(List.of(SPU_ID));

        List<Long> spuIds = storeGoodsProvider.querySpuIdsByGoodsIds(
                StoreGoodsIdsRpcQuery.of(CHANNEL_ID, List.of(11L, 12L)));

        assertEquals(List.of(SPU_ID), spuIds);
        verify(storeGoodsDomain).querySpuIdsByGoodsIds(CHANNEL_ID, List.of(11L, 12L));
    }
}
