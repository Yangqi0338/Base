package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.req.GoodsStateAlterReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 不可售 SKU 铺货过滤测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("不可售 SKU 铺货过滤")
class StoreGoodsDomainImplUnavailableSkuTest {

    private static final Long SPU_ID = 10L;
    private static final Long CHANNEL_ID = 20L;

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
    @DisplayName("平台重新上架只恢复可售 SKU 行")
    void restoresOnlyAvailableSkuRows() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(1L, StoreGoodsEnum.Type.SPU, 0L, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_UNLISTED),
                row(2L, StoreGoodsEnum.Type.SKU, 11L, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_UNLISTED),
                row(3L, StoreGoodsEnum.Type.SKU, 12L, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_UNLISTED)));
        when(goodsApi.skuList(SPU_ID)).thenReturn(List.of(sku(11L, 1), sku(12L, 0)));

        storeGoodsDomain.upDownEvent(SpuEnum.State.SALE, List.of(SPU_ID));

        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        ArgumentCaptor<StoreGoodsDTO> dtoCaptor = ArgumentCaptor.forClass(StoreGoodsDTO.class);
        verify(storeGoodsRepository).update(dtoCaptor.capture(), queryCaptor.capture());
        assertEquals(StoreGoodsEnum.State.UNLISTED, dtoCaptor.getValue().getState());
        assertEquals(StoreGoodsEnum.SubState.NONE, dtoCaptor.getValue().getSubState());
        assertEquals(List.of(1L, 2L), queryCaptor.getValue().getIdList());
    }

    @Test
    @DisplayName("按商品上架跳过不可售 SKU 行")
    void listingByGoodsIdSkipsUnavailableSkuRows() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.YES);
        when(goodsApi.skuList(SPU_ID)).thenReturn(List.of(sku(11L, 1), sku(12L, 0)));
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setState(SpuEnum.State.SALE);
        when(goodsApi.spuList(List.of(SPU_ID))).thenReturn(List.of(spu));
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                pricedRow(1L, StoreGoodsEnum.Type.SPU, 0L, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.NONE),
                pricedRow(2L, StoreGoodsEnum.Type.SKU, 11L, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.NONE),
                pricedRow(3L, StoreGoodsEnum.Type.SKU, 12L, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_UNLISTED)));
        when(storeGoodsRepository.update(any(), any())).thenReturn(0);

        GoodsStateAlterReq req = new GoodsStateAlterReq();
        req.setGoodsId(SPU_ID);
        req.setChannelId(CHANNEL_ID);
        req.setStoreId(CHANNEL_ID);
        req.setState(StoreGoodsEnum.State.LISTED.getCode());
        storeGoodsDomain.alterGoodsState(req);

        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).update(any(), queryCaptor.capture());
        assertEquals(List.of(1L, 2L), queryCaptor.getValue().getIdList());
    }

    @Test
    @DisplayName("快照刷新不为不可售 SKU 补行")
    void refreshSnapshotSkipsUnavailableSkuNewRow() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setState(SpuEnum.State.SALE);
        when(goodsApi.spu(SPU_ID)).thenReturn(spu);
        when(goodsApi.skuList(SPU_ID)).thenReturn(List.of(sku(11L, 1), sku(12L, 0)));
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(1L, StoreGoodsEnum.Type.SPU, 0L, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.NONE)));

        storeGoodsDomain.refreshSnapshot(SPU_ID);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchSave(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(11L, captor.getValue().get(0).getSkuId());
    }

    @Test
    @DisplayName("新选品不为不可售 SKU 建行")
    void newDistributionSkipsUnavailableSkuRows() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setState(SpuEnum.State.SALE);
        when(goodsApi.spu(SPU_ID)).thenReturn(spu);
        when(goodsApi.skuList(SPU_ID)).thenReturn(List.of(sku(11L, 1), sku(12L, 0)));
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of());
        when(storeGoodsRepository.save(any())).thenAnswer(invocation -> {
            StoreGoodsDTO saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        storeGoodsDomain.goodsDistributionIgnoreScope(CHANNEL_ID, SPU_ID);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchSave(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(11L, captor.getValue().get(0).getSkuId());
    }

    private StoreGoodsDTO row(Long id, StoreGoodsEnum.Type type, Long skuId, StoreGoodsEnum.State state,
                              StoreGoodsEnum.SubState subState) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setId(id);
        row.setSpuId(SPU_ID);
        row.setSkuId(skuId);
        row.setDataType(type);
        row.setState(state);
        row.setSubState(subState);
        row.setChannelId(CHANNEL_ID);
        row.setStoreId(CHANNEL_ID);
        return row;
    }

    private StoreGoodsDTO pricedRow(Long id, StoreGoodsEnum.Type type, Long skuId, StoreGoodsEnum.State state,
                                    StoreGoodsEnum.SubState subState) {
        StoreGoodsDTO row = row(id, type, skuId, state, subState);
        row.setSellPrice(Money.of(10000));
        row.setSupplierPrice(Money.of(8000));
        return row;
    }

    private ApiSkuVO sku(Long id, Integer salesStatus) {
        ApiSkuVO sku = new ApiSkuVO();
        sku.setId(id);
//        sku.setSalesStatus(salesStatus);
        return sku;
    }
}
