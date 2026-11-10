package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 样式发布选品链路测试
 *
 * <p>锁定三条口径: ①样式发布无视选品范围且按商品主数据落库; ②铺货记录ID→SPU ID
 * 解析按渠道商隔离; ③样板店同步按 SPU 判重且不覆盖目标已有选品</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("样式发布选品链路")
class StoreGoodsDomainImplStyleSelectTest {

    /** 渠道商账号ID */
    private static final Long CHANNEL_ID = 2001L;
    /** 样板店渠道商账号ID */
    private static final Long MODEL_SHOP_CHANNEL_ID = 3001L;
    /** SPU ID */
    private static final Long SPU_ID = 9001L;
    /** 目标渠道新SPU铺货行主键 */
    private static final Long TARGET_SPU_ROW_ID = 7001L;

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
    @DisplayName("无视选品范围: 市场范围查不到也按商品主数据创建SPU+SKU行")
    void shouldCreateRowsIgnoringMarketScope() {
        when(goodsApi.spu(SPU_ID)).thenReturn(spu());
        when(goodsApi.skuList(SPU_ID)).thenReturn(List.of(sku(101L, 900L), sku(102L, 950L)));
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of());
        when(storeGoodsRepository.save(any())).thenAnswer(invocation -> {
            StoreGoodsDTO saved = invocation.getArgument(0);
            saved.setId(TARGET_SPU_ROW_ID);
            return saved;
        });

        storeGoodsDomain.goodsDistributionIgnoreScope(CHANNEL_ID, SPU_ID);

        verify(marketApi, never()).queryGoodsDistribution(any(), any());
        ArgumentCaptor<StoreGoodsDTO> spuCaptor = ArgumentCaptor.forClass(StoreGoodsDTO.class);
        verify(storeGoodsRepository).save(spuCaptor.capture());
        StoreGoodsDTO spuRow = spuCaptor.getValue();
        assertEquals(StoreGoodsEnum.Type.SPU, spuRow.getDataType());
        assertEquals(SPU_ID, spuRow.getSpuId());
        assertEquals(CHANNEL_ID, spuRow.getChannelId());
        assertEquals(CHANNEL_ID, spuRow.getStoreId());
        assertEquals(StoreGoodsEnum.State.UNLISTED, spuRow.getState());
        assertEquals(StoreGoodsEnum.SubState.PENDING_LISTING, spuRow.getSubState());
        assertEquals(1000L, spuRow.getSupplierPrice().getCent());

        ArgumentCaptor<List<StoreGoodsDTO>> skuCaptor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchSave(skuCaptor.capture());
        List<StoreGoodsDTO> skuRows = skuCaptor.getValue();
        assertEquals(2, skuRows.size());
        assertEquals(List.of(101L, 102L), skuRows.stream().map(StoreGoodsDTO::getSkuId).toList());
        assertEquals(List.of(TARGET_SPU_ROW_ID, TARGET_SPU_ROW_ID),
                skuRows.stream().map(StoreGoodsDTO::getGoodsId).toList());
        assertEquals(List.of(900L, 950L), skuRows.stream().map(row -> row.getSupplierPrice().getCent()).toList());
    }

    @Test
    @DisplayName("无视选品范围: 商品主数据不存在时跳过, 不抛选品异常")
    void shouldSkipWhenSpuMissing() {
        when(goodsApi.spu(SPU_ID)).thenReturn(null);

        storeGoodsDomain.goodsDistributionIgnoreScope(CHANNEL_ID, SPU_ID);

        verify(storeGoodsRepository, never()).save(any());
        verify(storeGoodsRepository, never()).batchSave(anyList());
    }

    @Test
    @DisplayName("铺货记录ID→SPU ID: 按渠道商与商品级行解析, spuId为空回退goodsId")
    void shouldResolveSpuIdsByChannelScopedRows() {
        StoreGoodsDTO mapped = new StoreGoodsDTO();
        mapped.setGoodsId(11L);
        mapped.setSpuId(SPU_ID);
        StoreGoodsDTO legacy = new StoreGoodsDTO();
        legacy.setGoodsId(12L);
        StoreGoodsDTO duplicated = new StoreGoodsDTO();
        duplicated.setGoodsId(13L);
        duplicated.setSpuId(SPU_ID);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(mapped, legacy, duplicated));

        List<Long> spuIds = storeGoodsDomain.querySpuIdsByGoodsIds(CHANNEL_ID, List.of(11L, 12L, 13L, 11L));

        assertEquals(List.of(SPU_ID, 12L), spuIds);
        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).queryDistributionsList(queryCaptor.capture());
        StoreGoodsQuery query = queryCaptor.getValue();
        assertEquals(CHANNEL_ID, query.getChannelId());
        assertEquals(StoreGoodsEnum.Type.SPU, query.getDataType());
        assertEquals(List.of(11L, 12L, 13L), query.getGoodsIds());
    }

    @Test
    @DisplayName("样板店同步: 目标渠道已有SPU时不复制、不覆盖")
    void shouldSkipSyncWhenTargetAlreadyDistributed() {
        when(storeGoodsRepository.queryChannelExistSpuIdList(CHANNEL_ID, List.of(SPU_ID)))
                .thenReturn(List.of(SPU_ID));

        int copied = storeGoodsDomain.syncModelShopGoods(MODEL_SHOP_CHANNEL_ID, CHANNEL_ID, List.of(SPU_ID));

        assertEquals(0, copied);
        verify(storeGoodsRepository).queryChannelExistSpuIdList(CHANNEL_ID, List.of(SPU_ID));
        verify(storeGoodsRepository, never()).save(any());
    }

    @Test
    @DisplayName("样板店同步: 仅复制目标缺失的SPU, 已有选品不删除")
    void shouldCopyOnlyMissingSpu() {
        Long existingSpuId = SPU_ID;
        Long missingSpuId = 9002L;
        when(storeGoodsRepository.queryChannelExistSpuIdList(CHANNEL_ID, List.of(existingSpuId, missingSpuId)))
                .thenReturn(List.of(existingSpuId));
        StoreGoodsDTO sourceSpu = new StoreGoodsDTO();
        sourceSpu.setId(600L);
        sourceSpu.setGoodsId(600L);
        sourceSpu.setSpuId(missingSpuId);
        sourceSpu.setDataType(StoreGoodsEnum.Type.SPU);
        StoreGoodsDTO sourceSku = new StoreGoodsDTO();
        sourceSku.setGoodsId(600L);
        sourceSku.setSpuId(missingSpuId);
        sourceSku.setSkuId(44L);
        sourceSku.setDataType(StoreGoodsEnum.Type.SKU);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(sourceSpu, sourceSku));
        when(storeGoodsRepository.save(any())).thenAnswer(invocation -> {
            StoreGoodsDTO saved = invocation.getArgument(0);
            saved.setId(TARGET_SPU_ROW_ID);
            return saved;
        });

        int copied = storeGoodsDomain.syncModelShopGoods(MODEL_SHOP_CHANNEL_ID, CHANNEL_ID,
                List.of(existingSpuId, missingSpuId));

        assertEquals(2, copied);
        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).queryDistributionsList(queryCaptor.capture());
        assertEquals(List.of(missingSpuId), queryCaptor.getValue().getSpuIdList());
        verify(storeGoodsRepository, never()).cancelSelected(any(), any());
    }

    @Test
    @DisplayName("样板店同步: 源铺货行按spuId查询, SKU行挂到新SPU行")
    void shouldCopyModelShopRowsBySpuId() {
        when(storeGoodsRepository.queryChannelExistSpuIdList(CHANNEL_ID, List.of(SPU_ID))).thenReturn(List.of());
        StoreGoodsDTO sourceSpu = new StoreGoodsDTO();
        sourceSpu.setId(500L);
        sourceSpu.setGoodsId(500L);
        sourceSpu.setSpuId(SPU_ID);
        sourceSpu.setDataType(StoreGoodsEnum.Type.SPU);
        sourceSpu.setSellPrice(Money.of(2000L));
        StoreGoodsDTO sourceSku = new StoreGoodsDTO();
        sourceSku.setId(501L);
        sourceSku.setGoodsId(500L);
        sourceSku.setSpuId(SPU_ID);
        sourceSku.setSkuId(33L);
        sourceSku.setDataType(StoreGoodsEnum.Type.SKU);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(sourceSpu, sourceSku));
        when(storeGoodsRepository.save(any())).thenAnswer(invocation -> {
            StoreGoodsDTO saved = invocation.getArgument(0);
            saved.setId(TARGET_SPU_ROW_ID);
            return saved;
        });

        int copied = storeGoodsDomain.syncModelShopGoods(MODEL_SHOP_CHANNEL_ID, CHANNEL_ID, List.of(SPU_ID));

        assertEquals(2, copied);
        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).queryDistributionsList(queryCaptor.capture());
        StoreGoodsQuery query = queryCaptor.getValue();
        assertEquals(MODEL_SHOP_CHANNEL_ID, query.getChannelId());
        assertEquals(List.of(SPU_ID), query.getSpuIdList());
        assertNull(query.getGoodsIds());
        ArgumentCaptor<List<StoreGoodsDTO>> skuCaptor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchSave(skuCaptor.capture());
        assertEquals(1, skuCaptor.getValue().size());
        assertEquals(TARGET_SPU_ROW_ID, skuCaptor.getValue().get(0).getGoodsId());
        assertEquals(CHANNEL_ID, skuCaptor.getValue().get(0).getChannelId());
    }

    @Test
    @DisplayName("常规选品: 市场范围查不到仍报选品无效, 不落库")
    void shouldKeepScopeCheckForNormalDistribution() {
        when(marketApi.queryGoodsDistribution(CHANNEL_ID, SPU_ID)).thenReturn(List.of());

        assertThrows(BusinessException.class,
                () -> storeGoodsDomain.goodsDistribution(CHANNEL_ID, SPU_ID));

        verifyNoInteractions(goodsApi);
        verify(storeGoodsRepository, never()).save(any());
    }

    /**
     * 构建商品主数据
     *
     * @return SPU
     */
    private static ApiSpuVO spu() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setName("测试商品");
        spu.setCode("SPU-9001");
        spu.setImg("img.png");
        spu.setCategoryId(88L);
        spu.setSalePrice(Money.of(1000L));
        spu.setUnitPrice(Money.of(2000L));
        return spu;
    }

    /**
     * 构建规格
     *
     * @param skuId 规格ID
     * @param salePrice 销售价(分)
     * @return 规格
     */
    private static ApiSkuVO sku(Long skuId, long salePrice) {
        ApiSkuVO sku = new ApiSkuVO();
        sku.setId(skuId);
        sku.setSalePrice(Money.of(salePrice));
        sku.setUnitPrice(Money.of(salePrice * 2));
        return sku;
    }
}
