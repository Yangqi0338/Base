package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StateNotifyDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.req.DistributionsUpdateReq;
import com.newzkl.platform.base.biz.store.model.req.StoreGoodsUpdateAggReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 铺货批量改价/上下架领域行为测试 (96-R2)
 *
 * <p>背景: 批量改价入参 {@code DistributionsUpdateReq} 只带铺货记录主键与售价, 不带数据类型,
 * 须按主键回查库内真实行判定父子, 并显式映射请求状态; 按入参 DTO 的 dataType 找父行恒为空,
 * 接口会恒报"选品无效或错误的状态"</p>
 *
 * @author KC
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("铺货批量改价/上下架-96-R2")
class StoreGoodsDomainImplUpdateAggTest {

    /**
     * 渠道商账号ID
     */
    private static final Long CHANNEL_ID = 2001L;

    /**
     * 商品级(SPU)铺货记录主键
     */
    private static final Long SPU_DISTRIBUTION_ID = 11L;

    /**
     * 第一条规格级(SKU)铺货记录主键
     */
    private static final Long SKU_DISTRIBUTION_ID_1 = 12L;

    /**
     * 第二条规格级(SKU)铺货记录主键
     */
    private static final Long SKU_DISTRIBUTION_ID_2 = 13L;

    /**
     * 商品(spu)ID
     */
    private static final Long SPU_ID = 9001L;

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
    @DisplayName("入参无 dataType: 按主键回查定位父行, 上架成功且父行取最小售价")
    void shouldResolveParentRowByIdAndUseMinSellPrice() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.YES);
        // 父行故意排在中间, 证明判定依据是回查到的数据类型而非数组首项位置
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.State.LISTED, "39.90"),
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.LISTED, "45.00"),
                updateReq(SKU_DISTRIBUTION_ID_2, StoreGoodsEnum.State.LISTED, "35.50"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                dbRow(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.Type.SKU),
                dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU),
                dbRow(SKU_DISTRIBUTION_ID_2, StoreGoodsEnum.Type.SKU)));
        // 上架守卫要求商品在售, 桩为 SALE
        when(goodsApi.spuList(anyList())).thenReturn(List.of(onSaleSpu()));

        StateNotifyDTO notify = storeGoodsDomain.updateAgg(req);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchUpdateStoreGoods(captor.capture());
        List<StoreGoodsDTO> saved = captor.getValue();
        assertEquals(3, saved.size(), "三条铺货行全部落库");
        StoreGoodsDTO parentSaved = parentRow(saved);
        assertEquals(3550L, parentSaved.getSellPrice().getCent(), "父行取本次提交内最小售价");
        assertNotNull(parentSaved.getUpTime(), "上架刷新上架时间");
        saved.forEach(row -> assertEquals(StoreGoodsEnum.State.LISTED, row.getState(), "请求状态显式映射到铺货行"));
        assertEquals(SPU_DISTRIBUTION_ID, notify.getDistributionId(), "回填父行铺货记录ID");
        assertEquals(SPU_ID, notify.getGoodsId(), "回填父行 spuId");
        assertEquals(StoreGoodsEnum.State.LISTED, notify.getGoodsState(), "回填目标状态");
        assertEquals(CHANNEL_ID, notify.getChannelId(), "回填渠道商ID");
    }

    @Test
    @DisplayName("主键不存在或非本人名下: 业务异常且不落库")
    void shouldRejectWhenRowMissingOrNotOwned() {
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.LISTED, "10.00"),
                updateReq(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.State.LISTED, "10.00"));
        // 渠道商不符或已逻辑删除: 只有父行回查得到, 规格行查不到
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList()))
                .thenReturn(List.of(dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU)));

        BusinessException exception = assertThrows(BusinessException.class, () -> storeGoodsDomain.updateAgg(req));

        assertTrue(exception.getMessage().contains("选品无效或错误的状态"), exception.getMessage());
        verify(storeGoodsRepository, never()).batchUpdateStoreGoods(any());
    }

    @Test
    @DisplayName("父行平台下架: 拒绝更新")
    void shouldRejectWhenParentPlatformUnlisted() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.YES);
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.LISTED, "10.00"),
                updateReq(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.State.LISTED, "10.00"));
        StoreGoodsDTO parent = dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU);
        parent.setState(StoreGoodsEnum.State.UNLISTED);
        parent.setSubState(StoreGoodsEnum.SubState.PLATFORM_UNLISTED);
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList()))
                .thenReturn(List.of(parent, dbRow(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.Type.SKU)));

        BusinessException exception = assertThrows(BusinessException.class, () -> storeGoodsDomain.updateAgg(req));

        assertTrue(exception.getMessage().contains("选品无效或错误的状态"), exception.getMessage());
        verify(storeGoodsRepository, never()).batchUpdateStoreGoods(any());
    }

    @Test
    @DisplayName("渠道商下架平台门店下架行: 保留平台禁售子状态")
    void shouldPreservePlatformStoreSubStateOnAggUnlist() {
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.UNLISTED, "10.00"));
        StoreGoodsDTO parent = dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU);
        parent.setState(StoreGoodsEnum.State.UNLISTED);
        parent.setSubState(StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED);
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList()))
                .thenReturn(List.of(parent));

        storeGoodsDomain.updateAgg(req);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchUpdateStoreGoods(captor.capture());
        assertEquals(StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED,
                captor.getValue().get(0).getSubState(), "平台禁售原因不得被洗成渠道商自行下架");
    }

    @Test
    @DisplayName("回查结果无商品级父行: 业务异常")
    void shouldRejectWhenNoSpuRowFound() {
        // 主键均存在但数据类型全是规格级, 不存在可回填状态的父行
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.LISTED, "10.00"),
                updateReq(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.State.LISTED, "10.00"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SKU),
                dbRow(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.Type.SKU)));

        BusinessException exception = assertThrows(BusinessException.class, () -> storeGoodsDomain.updateAgg(req));

        assertTrue(exception.getMessage().contains("选品无效或错误的状态"), exception.getMessage());
        verify(storeGoodsRepository, never()).batchUpdateStoreGoods(any());
    }

    @Test
    @DisplayName("销售价非正: 拒绝更新且不落库")
    void shouldRejectWhenSellPriceNotPositive() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.YES);
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.LISTED, "0"),
                updateReq(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.State.LISTED, "-1"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU),
                dbRow(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.Type.SKU)));

        BusinessException exception = assertThrows(BusinessException.class, () -> storeGoodsDomain.updateAgg(req));

        assertTrue(exception.getMessage().contains("销售价为空或小于0"), exception.getMessage());
        verify(storeGoodsRepository, never()).batchUpdateStoreGoods(any());
    }

    @Test
    @DisplayName("上架守卫: 未购买门店时改价照常保存, 不走上架")
    void shouldSavePriceWithoutListingWhenStoreNotPurchased() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.NO);
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.LISTED, "39.90"),
                updateReq(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.State.LISTED, "35.50"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU),
                dbRow(SKU_DISTRIBUTION_ID_1, StoreGoodsEnum.Type.SKU)));

        storeGoodsDomain.updateAgg(req);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchUpdateStoreGoods(captor.capture());
        List<StoreGoodsDTO> saved = captor.getValue();
        assertEquals(2, saved.size(), "改价仍落库");
        saved.forEach(row -> {
            assertNull(row.getState(), "未购买门店不得置上架状态");
            assertNull(row.getUpTime(), "未实际上架不刷新上架时间");
        });
        assertEquals(3990L, saved.get(0).getSellPrice().getCent());
        assertEquals(3550L, saved.get(1).getSellPrice().getCent());
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
        verify(userCollectionApi, never()).validUserCollection(anyList(), any());
    }

    @Test
    @DisplayName("上架守卫: 门店购买状态缺失时同样只改价不上架")
    void shouldSavePriceWithoutListingWhenStorePermissionMissing() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(null);
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.LISTED, "39.90"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU)));

        storeGoodsDomain.updateAgg(req);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchUpdateStoreGoods(captor.capture());
        StoreGoodsDTO saved = captor.getValue().get(0);
        assertNull(saved.getState(), "未购买门店不得置上架状态");
        assertEquals(3990L, saved.getSellPrice().getCent(), "售价照常落库");
    }

    @Test
    @DisplayName("上架守卫: 已上架行未购买门店时改价不重复走上架")
    void shouldSavePriceWithoutRelistingWhenRowAlreadyListed() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.NO);
        StoreGoodsDTO parent = dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU);
        parent.setState(StoreGoodsEnum.State.LISTED);
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.LISTED, "39.90"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(parent));

        storeGoodsDomain.updateAgg(req);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchUpdateStoreGoods(captor.capture());
        StoreGoodsDTO saved = captor.getValue().get(0);
        assertNull(saved.getState(), "未购买门店不得覆盖库内状态");
        assertNull(saved.getUpTime(), "不重复刷新上架时间");
        assertEquals(3990L, saved.getSellPrice().getCent());
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("纯改价: 未购买门店不影响售价保存且不改状态")
    void shouldSavePriceWhenStoreNotPurchased() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.NO);
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, null, "39.90"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                dbRow(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU)));

        storeGoodsDomain.updateAgg(req);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchUpdateStoreGoods(captor.capture());
        List<StoreGoodsDTO> saved = captor.getValue();
        assertEquals(1, saved.size());
        assertEquals(3990L, saved.get(0).getSellPrice().getCent());
        assertEquals(null, saved.get(0).getState(), "纯改价不得覆盖库内状态");
    }

    /**
     * 组装批量改价入参
     *
     * @param updateReqs 铺货行更新请求
     * @return 批量改价入参
     */
    private static StoreGoodsUpdateAggReq aggReq(DistributionsUpdateReq... updateReqs) {
        StoreGoodsUpdateAggReq req = new StoreGoodsUpdateAggReq();
        req.setChannelId(CHANNEL_ID);
        req.setUpdateReqs(List.of(updateReqs));
        return req;
    }

    /**
     * 组装单条铺货行更新请求
     *
     * @param id            铺货记录主键
     * @param goodsState    目标状态
     * @param sellPriceYuan 销售价(元)
     * @return 铺货行更新请求
     */
    private static DistributionsUpdateReq updateReq(Long id, StoreGoodsEnum.State goodsState, String sellPriceYuan) {
        DistributionsUpdateReq req = new DistributionsUpdateReq();
        req.setId(id);
        req.setGoodsState(goodsState);
        req.setSellPrice(Money.of(sellPriceYuan));
        return req;
    }

    /**
     * 组装回查命中的铺货行, 库内状态取下架
     *
     * @param id       铺货记录主键
     * @param dataType 数据类型
     * @return 铺货行
     */
    private static StoreGoodsDTO dbRow(Long id, StoreGoodsEnum.Type dataType) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setId(id);
        row.setDataType(dataType);
        row.setState(StoreGoodsEnum.State.UNLISTED);
        row.setSpuId(SPU_ID);
        row.setGoodsId(SPU_ID);
        row.setChannelId(CHANNEL_ID);
        row.setSupplierPrice(Money.of("10.00"));
        return row;
    }

    /**
     * 组装在售商品(spu.state=SALE)
     *
     * @return 商品信息
     */
    private static ApiSpuVO onSaleSpu() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setState(SpuEnum.State.SALE);
        return spu;
    }

    /**
     * 取落库列表中的父行
     *
     * @param rows 落库的铺货行
     * @return 父行
     */
    private static StoreGoodsDTO parentRow(List<StoreGoodsDTO> rows) {
        return rows.stream()
                .filter(row -> SPU_DISTRIBUTION_ID.equals(row.getId()))
                .findFirst()
                .orElseThrow();
    }
}
