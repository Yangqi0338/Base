package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.vo.DistributionGoodsInfoVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 常规选品在售态校验测试
 *
 * <p>锁定口径: 渠道商点击选品时, 非在售商品(平台下架/供应商下架/仓库中/初始化)一律拒绝且不落库,
 * 在售商品保持原有铺货行为, 市场选品范围校验仍优先于在售校验</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("常规选品在售态校验")
class StoreGoodsDomainImplOffShelfSelectTest {

    /** 渠道商账号ID */
    private static final Long CHANNEL_ID = 2001L;
    /** SPU ID */
    private static final Long SPU_ID = 9001L;
    /** 新建SPU铺货行主键 */
    private static final Long SPU_ROW_ID = 7001L;
    /** 商品已下架错误码 */
    private static final Integer OFF_SHELF_CODE = 1106;
    /** 商品已下架提示文案 */
    private static final String OFF_SHELF_MESSAGE = "该商品已下架，请刷新";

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
    @DisplayName("平台下架商品: 选品抛1106且不落库")
    void shouldRejectPlatformDownGoods() {
        when(marketApi.queryGoodsDistribution(CHANNEL_ID, SPU_ID)).thenReturn(marketGoodsInfos());
        when(goodsApi.spu(SPU_ID)).thenReturn(spu(SpuEnum.State.PLATFORM_DOWN));
        stubCreationalRepository();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.goodsDistribution(CHANNEL_ID, SPU_ID));

        assertEquals(OFF_SHELF_CODE, ex.getCode());
        assertEquals(OFF_SHELF_MESSAGE, ex.getMessage());
        verify(storeGoodsRepository, never()).save(any());
        verify(storeGoodsRepository, never()).batchSave(anyList());
    }

    @ParameterizedTest(name = "{0} 状态: 选品抛1106且不落库")
    @EnumSource(value = SpuEnum.State.class, names = {"DOWN", "STORE", "INIT"})
    @DisplayName("其它非在售状态: 选品抛1106且不落库")
    void shouldRejectOtherNonSaleStates(SpuEnum.State state) {
        when(marketApi.queryGoodsDistribution(CHANNEL_ID, SPU_ID)).thenReturn(marketGoodsInfos());
        when(goodsApi.spu(SPU_ID)).thenReturn(spu(state));
        stubCreationalRepository();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.goodsDistribution(CHANNEL_ID, SPU_ID));

        assertEquals(OFF_SHELF_CODE, ex.getCode());
        assertEquals(OFF_SHELF_MESSAGE, ex.getMessage());
        verify(storeGoodsRepository, never()).save(any());
        verify(storeGoodsRepository, never()).batchSave(anyList());
    }

    @Test
    @DisplayName("商品主数据不存在: 选品抛1106且不落库")
    void shouldRejectMissingSpu() {
        when(marketApi.queryGoodsDistribution(CHANNEL_ID, SPU_ID)).thenReturn(marketGoodsInfos());
        when(goodsApi.spu(SPU_ID)).thenReturn(null);
        stubCreationalRepository();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.goodsDistribution(CHANNEL_ID, SPU_ID));

        assertEquals(OFF_SHELF_CODE, ex.getCode());
        assertEquals(OFF_SHELF_MESSAGE, ex.getMessage());
        verify(storeGoodsRepository, never()).save(any());
        verify(storeGoodsRepository, never()).batchSave(anyList());
    }

    @Test
    @DisplayName("在售商品: 选品照常创建SPU与SKU铺货行")
    void shouldDistributeOnSaleGoods() {
        when(marketApi.queryGoodsDistribution(CHANNEL_ID, SPU_ID)).thenReturn(marketGoodsInfos());
        when(goodsApi.spu(SPU_ID)).thenReturn(spu(SpuEnum.State.SALE));
        stubCreationalRepository();

        storeGoodsDomain.goodsDistribution(CHANNEL_ID, SPU_ID);

        ArgumentCaptor<StoreGoodsDTO> spuCaptor = ArgumentCaptor.forClass(StoreGoodsDTO.class);
        verify(storeGoodsRepository).save(spuCaptor.capture());
        StoreGoodsDTO spuRow = spuCaptor.getValue();
        assertEquals(StoreGoodsEnum.Type.SPU, spuRow.getDataType());
        assertEquals(StoreGoodsEnum.State.UNLISTED, spuRow.getState());
        assertEquals(StoreGoodsEnum.SubState.PENDING_LISTING, spuRow.getSubState());
        assertEquals("SPU-9001", spuRow.getSpuCode());
        verify(storeGoodsRepository).batchSave(anyList());
    }

    @Test
    @DisplayName("选品范围校验优先: 范围不通过保持原错误且不读商品状态")
    void shouldKeepScopeCheckBeforeStateCheck() {
        when(marketApi.queryGoodsDistribution(CHANNEL_ID, SPU_ID)).thenReturn(List.of());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.goodsDistribution(CHANNEL_ID, SPU_ID));

        assertEquals(4100, ex.getCode());
        verifyNoInteractions(goodsApi);
        verify(storeGoodsRepository, never()).save(any());
    }

    /**
     * 模拟铺货落库可正常执行(旧实现下选品会静默成功)
     */
    private void stubCreationalRepository() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of());
        when(storeGoodsRepository.save(any())).thenAnswer(invocation -> {
            StoreGoodsDTO saved = invocation.getArgument(0);
            saved.setId(SPU_ROW_ID);
            return saved;
        });
    }

    /**
     * 构建选品范围内的市场铺货快照
     *
     * @return SPU 行 + SKU 行
     */
    private static List<DistributionGoodsInfoVO> marketGoodsInfos() {
        DistributionGoodsInfoVO spuRow = new DistributionGoodsInfoVO();
        spuRow.setSpuId(SPU_ID);
        spuRow.setSkuId(0L);
        spuRow.setName("测试商品");
        spuRow.setSellPrice(Money.of(1000L));
        spuRow.setUnitPrice(Money.of(2000L));
        DistributionGoodsInfoVO skuRow = new DistributionGoodsInfoVO();
        skuRow.setSpuId(SPU_ID);
        skuRow.setSkuId(101L);
        skuRow.setName("测试商品");
        skuRow.setSellPrice(Money.of(1000L));
        skuRow.setUnitPrice(Money.of(2000L));
        return List.of(spuRow, skuRow);
    }

    /**
     * 构建商品主数据
     *
     * @param state 商品状态
     * @return SPU
     */
    private static ApiSpuVO spu(SpuEnum.State state) {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setName("测试商品");
        spu.setCode("SPU-9001");
        spu.setState(state);
        return spu;
    }
}
