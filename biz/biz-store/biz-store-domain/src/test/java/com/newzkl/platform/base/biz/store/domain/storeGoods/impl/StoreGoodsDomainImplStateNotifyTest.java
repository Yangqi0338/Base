package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.req.DistributionsUpdateReq;
import com.newzkl.platform.base.biz.store.model.req.GoodsStateAlterReq;
import com.newzkl.platform.base.biz.store.model.req.StoreGoodsUpdateAggReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 铺货上下架商品位 / 收藏联动测试 (96 F3 + F4)
 *
 * @author KC
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("铺货上下架商品位/收藏联动-96-F3")
class StoreGoodsDomainImplStateNotifyTest {

    /**
     * 渠道商账号ID
     */
    private static final Long CHANNEL_ID = 2001L;

    /**
     * 商品级(SPU)铺货记录主键
     */
    private static final Long SPU_DISTRIBUTION_ID = 11L;

    /**
     * 规格级(SKU)铺货记录主键
     */
    private static final Long SKU_DISTRIBUTION_ID = 12L;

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
        // 联动用例默认已购门店, 避免上架前置校验拦截
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.YES);
    }

    @Test
    @DisplayName("F3 上架: 扣 1 个商品位(joinRecordKey=铺货主键)并置收藏有效")
    void shouldDeductSeatAndActivateCollectionOnListing() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "39.90")));
        when(storeGoodsRepository.update(any(), any())).thenReturn(1);
        stubSpuState(SpuEnum.State.SALE);

        storeGoodsDomain.alterGoodsState(stateReq(StoreGoodsEnum.State.LISTED));

        verify(goodsSeatApi).subChannelGoodsSeat(any(), eq(CHANNEL_ID), eq(1), eq(String.valueOf(SPU_DISTRIBUTION_ID)));
        verify(userCollectionApi).validUserCollection(List.of(SPU_DISTRIBUTION_ID), Boolean.TRUE);
        verify(goodsSeatApi, never()).addChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("F3 额度不足: 抛「剩余商品位不足，请充值」且不再联动收藏")
    void shouldRollbackWhenSeatNotEnough() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "39.90")));
        when(storeGoodsRepository.update(any(), any())).thenReturn(1);
        stubSpuState(SpuEnum.State.SALE);
        doThrow(new BusinessException(BaseErrorCode.PARAM, "剩余商品位不足，请充值"))
                .when(goodsSeatApi).subChannelGoodsSeat(any(), any(), any(), any());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(stateReq(StoreGoodsEnum.State.LISTED)));

        assertTrue(exception.getMessage().contains("剩余商品位不足，请充值"), exception.getMessage());
        verify(userCollectionApi, never()).validUserCollection(anyList(), any());
    }

    @Test
    @DisplayName("F3 下架: 返 1 个商品位并置收藏失效")
    void shouldReturnSeatAndInvalidateCollectionOnUnlisting() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED, "39.90")));
        when(storeGoodsRepository.update(any(), any())).thenReturn(1);

        storeGoodsDomain.alterGoodsState(stateReq(StoreGoodsEnum.State.UNLISTED));

        verify(goodsSeatApi).addChannelGoodsSeat(any(), eq(CHANNEL_ID), eq(1), eq(String.valueOf(SPU_DISTRIBUTION_ID)));
        verify(userCollectionApi).validUserCollection(List.of(SPU_DISTRIBUTION_ID), Boolean.FALSE);
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("F3 平台下架: 不返商品位、不扣位")
    void shouldNotReturnSeatOnPlatformUnlisted() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED, "39.90")));
        when(storeGoodsRepository.update(any(), any())).thenReturn(1);

        storeGoodsDomain.upDownEvent(SpuEnum.State.PLATFORM_DOWN, List.of(SPU_ID));

        verify(goodsSeatApi, never()).addChannelGoodsSeat(any(), any(), any(), any());
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("F3 重复上架: 原状态已是 LISTED 时不重复扣位、不重复联动")
    void shouldNotDeductTwiceWhenListingRepeated() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED, "39.90")));
        when(storeGoodsRepository.update(any(), any())).thenReturn(1);
        stubSpuState(SpuEnum.State.SALE);

        storeGoodsDomain.alterGoodsState(stateReq(StoreGoodsEnum.State.LISTED));

        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
        verify(userCollectionApi, never()).validUserCollection(anyList(), any());
    }

    @Test
    @DisplayName("F3 条件更新未命中(0 行): 不触发联动")
    void shouldNotNotifyWhenNoRowUpdated() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "39.90")));
        when(storeGoodsRepository.update(any(), any())).thenReturn(0);
        stubSpuState(SpuEnum.State.SALE);

        storeGoodsDomain.alterGoodsState(stateReq(StoreGoodsEnum.State.LISTED));

        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
        verify(userCollectionApi, never()).validUserCollection(anyList(), any());
    }

    @Test
    @DisplayName("F4 上架守卫: 平台门店下架同样拒绝渠道商上架")
    void shouldRejectListingWhenPlatformStoreUnlisted() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED, "39.90")));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(stateReq(StoreGoodsEnum.State.LISTED)));

        assertTrue(exception.getMessage().contains("商品已平台下架，无法上架"), exception.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("F3 平台门店上架=解除禁售: 不扣商品位、不改收藏(不代渠道商上架)")
    void shouldNotNotifyOnPlatformStoreListed() {
        when(storeGoodsRepository.detail(any())).thenReturn(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED, "39.90"));
        when(goodsApi.spu(SPU_ID)).thenReturn(onSaleSpu());

        storeGoodsDomain.platformStoreListed(SPU_DISTRIBUTION_ID);

        verify(storeGoodsRepository).platformStoreListed(SPU_DISTRIBUTION_ID);
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
        verify(goodsSeatApi, never()).addChannelGoodsSeat(any(), any(), any(), any());
        verify(userCollectionApi, never()).validUserCollection(anyList(), any());
    }

    @Test
    @DisplayName("F3 平台门店下架: 不返商品位, 仅置收藏失效")
    void shouldInvalidateCollectionOnPlatformStoreUnlisted() {
        when(storeGoodsRepository.detail(any())).thenReturn(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED, "39.90"));
        when(goodsApi.spu(SPU_ID)).thenReturn(onSaleSpu());

        storeGoodsDomain.platformStoreUnlisted(SPU_DISTRIBUTION_ID);

        verify(storeGoodsRepository).platformStoreUnlisted(SPU_DISTRIBUTION_ID);
        verify(userCollectionApi).validUserCollection(List.of(SPU_DISTRIBUTION_ID), Boolean.FALSE);
        verify(goodsSeatApi, never()).addChannelGoodsSeat(any(), any(), any(), any());
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("F3 改价路径: 显式带状态且与父行原状态不同才通知")
    void shouldNotifyOnAggStateChange() {
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED, "19.90"),
                row(SKU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SKU, StoreGoodsEnum.State.LISTED, "19.90")));

        storeGoodsDomain.updateAgg(aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.UNLISTED, "29.90"),
                updateReq(SKU_DISTRIBUTION_ID, null, "29.90")));

        verify(goodsSeatApi).addChannelGoodsSeat(any(), eq(CHANNEL_ID), eq(1), eq(String.valueOf(SPU_DISTRIBUTION_ID)));
        verify(userCollectionApi).validUserCollection(List.of(SPU_DISTRIBUTION_ID), Boolean.FALSE);
    }

    @Test
    @DisplayName("F3 纯改价: 不传状态时不做任何联动")
    void shouldNotNotifyOnPurePriceUpdate() {
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED, "19.90")));

        storeGoodsDomain.updateAgg(aggReq(updateReq(SPU_DISTRIBUTION_ID, null, "29.90")));

        verify(goodsSeatApi, never()).addChannelGoodsSeat(any(), any(), any(), any());
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
        verify(userCollectionApi, never()).validUserCollection(anyList(), any());
    }

    /**
     * 组装上下架入参(单条按商品ID路径)
     *
     * @param state 目标状态
     * @return 上下架入参
     */
    private static GoodsStateAlterReq stateReq(StoreGoodsEnum.State state) {
        GoodsStateAlterReq req = new GoodsStateAlterReq();
        req.setChannelId(CHANNEL_ID);
        req.setGoodsId(SPU_ID);
        req.setState(state.getCode());
        return req;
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
        req.setUpdateReqs(Arrays.asList(updateReqs));
        return req;
    }

    /**
     * 组装单条铺货行更新请求
     *
     * @param id            铺货记录主键
     * @param goodsState    目标状态, null 表示只改价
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
     * 组装铺货行
     *
     * @param id            铺货记录主键
     * @param dataType      数据类型
     * @param state         库内状态
     * @param sellPriceYuan 库内售价(元)
     * @return 铺货行
     */
    private static StoreGoodsDTO row(Long id, StoreGoodsEnum.Type dataType, StoreGoodsEnum.State state,
                                     String sellPriceYuan) {
        return row(id, dataType, state, StoreGoodsEnum.SubState.NONE, sellPriceYuan);
    }

    /**
     * 组装铺货行(指定子状态)
     *
     * @param id            铺货记录主键
     * @param dataType      数据类型
     * @param state         库内状态
     * @param subState      库内子状态
     * @param sellPriceYuan 库内售价(元)
     * @return 铺货行
     */
    private static StoreGoodsDTO row(Long id, StoreGoodsEnum.Type dataType, StoreGoodsEnum.State state,
                                     StoreGoodsEnum.SubState subState, String sellPriceYuan) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setId(id);
        row.setDataType(dataType);
        row.setState(state);
        row.setSubState(subState);
        row.setSpuId(SPU_ID);
        row.setGoodsId(SPU_ID);
        row.setChannelId(CHANNEL_ID);
        row.setSellPrice(Money.of(sellPriceYuan));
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
     * 桩: 商品在售状态批量查询
     *
     * @param state 商品状态
     */
    private void stubSpuState(SpuEnum.State state) {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setState(state);
        when(goodsApi.spuList(anyList())).thenReturn(List.of(spu));
    }
}
