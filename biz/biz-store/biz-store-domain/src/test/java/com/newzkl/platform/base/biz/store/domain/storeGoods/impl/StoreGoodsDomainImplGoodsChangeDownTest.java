package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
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

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 商品信息变更联动下架测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("商品信息变更联动下架")
class StoreGoodsDomainImplGoodsChangeDownTest {

    private static final Long SPU_ID = 9001L;

    private static final Long CHANNEL_ID = 2001L;

    private static final Long SPU_ROW_ID = 11L;

    private static final Long SKU_ROW_ID = 12L;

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
    @DisplayName("只下架已上架行, 非已上架行保持原状")
    void shouldOnlyDownListedRows() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED,
                        StoreGoodsEnum.SubState.NONE),
                row(SKU_ROW_ID, StoreGoodsEnum.Type.SKU, StoreGoodsEnum.State.LISTED,
                        StoreGoodsEnum.SubState.NONE),
                row(21L, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.CHANNEL_UNLISTED),
                row(22L, StoreGoodsEnum.Type.SKU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_UNLISTED)));
        when(storeGoodsRepository.update(any(), any())).thenReturn(2);

        storeGoodsDomain.downByGoodsChange(SPU_ID);

        ArgumentCaptor<StoreGoodsDTO> dtoCaptor = ArgumentCaptor.forClass(StoreGoodsDTO.class);
        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).update(dtoCaptor.capture(), queryCaptor.capture());
        assertEquals(StoreGoodsEnum.State.UNLISTED, dtoCaptor.getValue().getState());
        assertEquals(StoreGoodsEnum.SubState.GOODS_CHANGED_UNLISTED, dtoCaptor.getValue().getSubState());
        assertEquals(List.of(StoreGoodsEnum.State.LISTED), queryCaptor.getValue().getStateList(),
                "条件更新只命中已上架行");
        assertEquals(List.of(SPU_ID), queryCaptor.getValue().getSpuIdList());
        verify(goodsSeatApi).addChannelGoodsSeat(eq(PurseEnum.User.CHANNEL), eq(CHANNEL_ID), eq(1),
                eq(String.valueOf(SPU_ROW_ID)));
        verify(userCollectionApi).validUserCollection(List.of(SPU_ROW_ID), Boolean.FALSE);
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("无已上架行: 不更新状态也不返位")
    void shouldSkipWhenNoListedRow() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.CHANNEL_UNLISTED)));

        storeGoodsDomain.downByGoodsChange(SPU_ID);

        verify(storeGoodsRepository, never()).update(any(), any());
        verify(goodsSeatApi, never()).addChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("条件更新未命中: 不返位, 保证重复消费幂等")
    void shouldNotNotifyWhenUpdateMisses() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED,
                        StoreGoodsEnum.SubState.NONE)));
        when(storeGoodsRepository.update(any(), any())).thenReturn(0);

        storeGoodsDomain.downByGoodsChange(SPU_ID);

        verify(goodsSeatApi, never()).addChannelGoodsSeat(any(), any(), any(), any());
        verify(userCollectionApi, never()).validUserCollection(any(), any());
    }

    @Test
    @DisplayName("无铺货行: 直接跳过")
    void shouldSkipWhenNoRows() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(Collections.emptyList());

        storeGoodsDomain.downByGoodsChange(SPU_ID);

        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("无商品级行时只按首个已上架行返位, 不按 SKU 行重复返位")
    void shouldNotifyOnceWhenNoSpuRow() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SKU_ROW_ID, StoreGoodsEnum.Type.SKU, StoreGoodsEnum.State.LISTED,
                        StoreGoodsEnum.SubState.NONE)));
        when(storeGoodsRepository.update(any(), any())).thenReturn(1);

        storeGoodsDomain.downByGoodsChange(SPU_ID);

        verify(goodsSeatApi).addChannelGoodsSeat(eq(PurseEnum.User.CHANNEL), eq(CHANNEL_ID), eq(1),
                eq(String.valueOf(SKU_ROW_ID)));
    }

    private static StoreGoodsDTO row(Long id, StoreGoodsEnum.Type dataType, StoreGoodsEnum.State state,
                                     StoreGoodsEnum.SubState subState) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setId(id);
        row.setDataType(dataType);
        row.setState(state);
        row.setSubState(subState);
        row.setSpuId(SPU_ID);
        row.setGoodsId(SPU_ID);
        row.setChannelId(CHANNEL_ID);
        row.setSellPrice(Money.of("39.90"));
        row.setSupplierPrice(Money.of("10.00"));
        return row;
    }
}
