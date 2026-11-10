package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.req.DistributionsUpdateReq;
import com.newzkl.platform.base.biz.store.model.req.GoodsStateAlterReq;
import com.newzkl.platform.base.biz.store.model.req.StoreGoodsUpdateAggReq;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionRandomVO;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * 铺货上下架 / 改价状态链路测试 (96 F1~F6)
 *
 * <p>覆盖: ①批量上下架按铺货主键置态; ②上架守卫(平台下架 / 商品未在售 / 售价非正);
 * ③改价与状态解耦(非 LISTED 态仍落库); ④出参状态与售价类型映射;
 * ⑤平台下架/恢复联动只动应有状态; ⑥平台门店上下架存在性与平台下架校验</p>
 *
 * @author KC
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("铺货上下架/改价状态链路-96")
class StoreGoodsDomainImplStateTest {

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
        // 默认已购门店; 未购门店用例自行覆盖为 NO/null
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.YES);
    }

    @Test
    @DisplayName("F1 批量上下架: 按铺货记录主键一次置态并刷新上架时间")
    void shouldAlterStateByIdList() {
        GoodsStateAlterReq req = stateReq(StoreGoodsEnum.State.LISTED);
        req.setIdList(List.of(SPU_DISTRIBUTION_ID, SKU_DISTRIBUTION_ID));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "39.90"),
                row(SKU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SKU, StoreGoodsEnum.State.UNLISTED, "39.90")));
        stubSpuState(SpuEnum.State.SALE);

        storeGoodsDomain.alterGoodsState(req);

        ArgumentCaptor<StoreGoodsDTO> dtoCaptor = ArgumentCaptor.forClass(StoreGoodsDTO.class);
        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).update(dtoCaptor.capture(), queryCaptor.capture());
        assertEquals(StoreGoodsEnum.State.LISTED, dtoCaptor.getValue().getState(), "批量目标状态");
        assertEquals(StoreGoodsEnum.SubState.NONE, dtoCaptor.getValue().getSubState(), "上架子状态为无");
        assertNotNull(dtoCaptor.getValue().getUpTime(), "上架刷新上架时间");
        assertEquals(List.of(SPU_DISTRIBUTION_ID, SKU_DISTRIBUTION_ID), queryCaptor.getValue().getIdList(),
                "批量条件按铺货记录主键");
        assertEquals(CHANNEL_ID, queryCaptor.getValue().getChannelId(), "批量条件带渠道商隔离");
    }

    @Test
    @DisplayName("F1 空入参与非法状态码: 显式报错不静默")
    void shouldRejectEmptyOrInvalidRequest() {
        GoodsStateAlterReq empty = stateReq(StoreGoodsEnum.State.LISTED);
        assertTrue(assertThrows(BusinessException.class, () -> storeGoodsDomain.alterGoodsState(empty))
                .getMessage().contains("商品ID不能为空"));

        GoodsStateAlterReq nullIdList = stateReq(StoreGoodsEnum.State.LISTED);
        nullIdList.setIdList(Arrays.asList((Long) null));
        assertTrue(assertThrows(BusinessException.class, () -> storeGoodsDomain.alterGoodsState(nullIdList))
                .getMessage().contains("铺货记录ID不能为空"));

        GoodsStateAlterReq invalidState = stateReq(null);
        invalidState.setIdList(List.of(SPU_DISTRIBUTION_ID));
        assertTrue(assertThrows(BusinessException.class, () -> storeGoodsDomain.alterGoodsState(invalidState))
                .getMessage().contains("商品状态无效"));
    }

    @Test
    @DisplayName("F2 上架守卫: 平台下架商品拒绝上架")
    void shouldRejectListingWhenPlatformUnlisted() {
        GoodsStateAlterReq req = stateReq(StoreGoodsEnum.State.LISTED);
        req.setGoodsId(SPU_ID);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_UNLISTED, "39.90")));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(req));

        assertTrue(exception.getMessage().contains("商品已平台下架，无法上架"), exception.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("F2 上架守卫: 商品非在售拒绝上架")
    void shouldRejectListingWhenSpuNotOnSale() {
        GoodsStateAlterReq req = stateReq(StoreGoodsEnum.State.LISTED);
        req.setGoodsId(SPU_ID);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "39.90")));
        stubSpuState(SpuEnum.State.DOWN);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(req));

        assertTrue(exception.getMessage().contains("商品未在售，无法上架"), exception.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("F2 上架守卫: 销售价为空或非正拒绝上架")
    void shouldRejectListingWhenSellPriceInvalid() {
        GoodsStateAlterReq req = stateReq(StoreGoodsEnum.State.LISTED);
        req.setGoodsId(SPU_ID);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "0")));
        stubSpuState(SpuEnum.State.SALE);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(req));

        assertTrue(exception.getMessage().contains("销售价为空或小于0"), exception.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("F2 上架守卫: 未购买门店的单条上架拒绝且不落库")
    void shouldRejectSingleListingWhenStoreNotPurchased() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.NO);
        GoodsStateAlterReq req = stateReq(StoreGoodsEnum.State.LISTED);
        req.setGoodsId(SPU_ID);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "39.90")));
        stubSpuState(SpuEnum.State.SALE);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(req));

        assertTrue(exception.getMessage().contains("未购买门店，无法上架商品"), exception.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("F2 上架守卫: 未购买门店的批量上架整批拒绝")
    void shouldRejectBatchListingWhenStoreNotPurchased() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.NO);
        GoodsStateAlterReq req = stateReq(StoreGoodsEnum.State.LISTED);
        req.setIdList(List.of(SPU_DISTRIBUTION_ID, SKU_DISTRIBUTION_ID));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "39.90"),
                row(SKU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SKU, StoreGoodsEnum.State.UNLISTED, "39.90")));
        stubSpuState(SpuEnum.State.SALE);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(req));

        assertTrue(exception.getMessage().contains("未购买门店，无法上架商品"), exception.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
        verify(goodsSeatApi, never()).subChannelGoodsSeat(any(), any(), any(), any());
    }

    @Test
    @DisplayName("F2 上架守卫: 门店购买状态缺失按未购买处理")
    void shouldRejectListingWhenStorePermissionMissing() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(null);
        GoodsStateAlterReq req = stateReq(StoreGoodsEnum.State.LISTED);
        req.setGoodsId(SPU_ID);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "39.90")));
        stubSpuState(SpuEnum.State.SALE);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(req));

        assertTrue(exception.getMessage().contains("未购买门店，无法上架商品"), exception.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("F2 未购买门店: 下架不受上架守卫影响")
    void shouldAllowUnlistingWhenStoreNotPurchased() {
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.NO);
        GoodsStateAlterReq req = stateReq(StoreGoodsEnum.State.UNLISTED);
        req.setGoodsId(SPU_ID);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED, "39.90")));

        storeGoodsDomain.alterGoodsState(req);

        verify(storeGoodsRepository).update(any(), any());
    }

    @Test
    @DisplayName("渠道商下架不得覆盖平台门店下架原因")
    void shouldNotOverwritePlatformStoreUnlistedOnChannelUnlist() {
        GoodsStateAlterReq req = stateReq(StoreGoodsEnum.State.UNLISTED);
        req.setGoodsId(SPU_ID);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED, "39.90")));

        storeGoodsDomain.alterGoodsState(req);

        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("F3 纯改价: 不传状态也落库, 且不改状态")
    void shouldSavePriceWithoutStateChange() {
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, null, "39.90"),
                updateReq(SKU_DISTRIBUTION_ID, null, "39.90"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED, "19.90"),
                row(SKU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SKU, StoreGoodsEnum.State.UNLISTED, "19.90")));

        storeGoodsDomain.updateAgg(req);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchUpdateStoreGoods(captor.capture());
        List<StoreGoodsDTO> saved = captor.getValue();
        assertEquals(2, saved.size(), "纯改价两行均落库");
        saved.forEach(row -> assertNull(row.getState(), "未传状态不得覆盖库内状态"));
        assertEquals(3990L, saved.get(0).getSellPrice().getCent(), "售价落库且保留角分");
    }

    @Test
    @DisplayName("F3 批量下架带售价: 状态与售价同时落库")
    void shouldSavePriceAndStateTogether() {
        StoreGoodsUpdateAggReq req = aggReq(
                updateReq(SPU_DISTRIBUTION_ID, StoreGoodsEnum.State.UNLISTED, "39.90"),
                updateReq(SKU_DISTRIBUTION_ID, null, "35.50"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED, "19.90"),
                row(SKU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SKU, StoreGoodsEnum.State.LISTED, "19.90")));

        storeGoodsDomain.updateAgg(req);

        ArgumentCaptor<List<StoreGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(storeGoodsRepository).batchUpdateStoreGoods(captor.capture());
        List<StoreGoodsDTO> saved = captor.getValue();
        assertEquals(2, saved.size(), "下架请求不再整批跳过");
        saved.forEach(row -> assertEquals(StoreGoodsEnum.State.UNLISTED, row.getState(), "显式状态映射到每行"));
        saved.forEach(row -> assertEquals(StoreGoodsEnum.SubState.CHANNEL_UNLISTED, row.getSubState(),
                "渠道商下架子状态"));
        assertEquals(3550L, saved.get(1).getSellPrice().getCent(), "规格行售价落库");
    }

    @Test
    @DisplayName("F4 详情出参: 上架状态与子状态分别序列化")
    void shouldMapDetailGoodsStateByEnumCode() throws Exception {
        StoreGoodsDTO dto = row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU,
                StoreGoodsEnum.State.UNLISTED, StoreGoodsEnum.SubState.PLATFORM_UNLISTED, "39.90");
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(dto));

        DistributionGoodsDetailRes res = storeGoodsDomain.getDistributionGoodsDetail(CHANNEL_ID, SPU_ID);

        assertEquals(StoreGoodsEnum.State.UNLISTED, res.getGoodsState(), "详情状态为下架");
        assertEquals(StoreGoodsEnum.SubState.PLATFORM_UNLISTED, res.getSubState(), "详情子状态为平台下架");
        assertFalse(res.getCanList(), "平台下架不可上架");
        JsonNode json = new ObjectMapper().readTree(new ObjectMapper().writeValueAsString(res));
        assertEquals(1, json.get("goodsState").asInt(), "出参状态码为 1 而不是 ordinal");
        assertEquals(-1, json.get("subState").asInt(), "出参子状态码为 -1");
    }

    @Test
    @DisplayName("F4 列表出参: 售价为 Money 且保留角分")
    void shouldKeepSellPricePrecisionInList() {
        Page<StoreGoodsDTO> page = new Page<>();
        page.setRecords(List.of(row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU,
                StoreGoodsEnum.State.LISTED, "39.90")));
        when(storeGoodsRepository.page(any())).thenReturn(page);
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setChannelId(CHANNEL_ID);

        Page<StoreGoodsRes> result = storeGoodsDomain.queryDistributions(query);

        assertEquals(3990L, result.getRecords().get(0).getSellPrice().getCent(), "39.90 元不得截断为 39 元");
    }

    @Test
    @DisplayName("F7 铺货列表: 只返回店铺行真实销量, 不叠加虚拟销量")
    void distributionList_shouldUseStoreRowSellNum() {
        StoreGoodsDTO dto = row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU,
                StoreGoodsEnum.State.LISTED, "39.90");
        dto.setSellNum(3);
        dto.setVirtualSaleNum(100);
        Page<StoreGoodsDTO> page = new Page<>();
        page.setRecords(List.of(dto));
        when(storeGoodsRepository.page(any())).thenReturn(page);
        when(goodsApi.spuList(anyList())).thenReturn(List.of());
        when(channelApi.channelInfoMap(anyList())).thenReturn(Collections.emptyMap());

        StoreGoodsRes res = storeGoodsDomain.queryDistributions(new StoreGoodsQuery()).getRecords().get(0);

        assertEquals(3, res.getSellNum());
    }

    @Test
    @DisplayName("F7 铺货详情: 使用店铺行真实销量, 不被 SPU 销量覆盖")
    void distributionDetail_shouldUseStoreRowSellNumInsteadOfSpu() {
        StoreGoodsDTO dto = row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU,
                StoreGoodsEnum.State.LISTED, "39.90");
        dto.setSellNum(3);
        dto.setVirtualSaleNum(100);
        // 第一次查 SPU 铺货行, 第二次查 SKU 铺货行
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(dto), List.of());
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setSellNum(100);
        when(goodsApi.spu(SPU_ID)).thenReturn(spu);
        when(goodsApi.skuList(SPU_ID)).thenReturn(List.of());

        DistributionGoodsDetailRes res = storeGoodsDomain.getDistributionGoodsDetail(CHANNEL_ID, SPU_ID);

        assertEquals(3, res.getSellNum());
    }

    @Test
    @DisplayName("F7 铺货出参: 随机/详情 VO 不再输出虚拟销量")
    void distributionVos_shouldNotSerializeVirtualSaleNum() throws Exception {
        StoreGoodsDTO dto = row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU,
                StoreGoodsEnum.State.LISTED, "39.90");
        dto.setSellNum(3);
        dto.setVirtualSaleNum(100);

        ObjectMapper mapper = new ObjectMapper();
        assertFalse(mapper.readTree(mapper.writeValueAsString(
                TransferUtils.transfer(dto, DistributionRandomVO.class))).has("virtualSaleNum"));
        assertFalse(mapper.readTree(mapper.writeValueAsString(
                TransferUtils.transfer(dto, DistributionGoodsDetailRes.class))).has("virtualSaleNum"));
    }

    @Test
    @DisplayName("F6 平台下架联动: 已上架与可下架原因行落平台下架, 待上架/门店下架不动")
    void shouldOnlyOverwriteListedAndUnlistedOnDown() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(1L, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.LISTED, "39.90"),
                row(2L, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.CHANNEL_UNLISTED, "39.90"),
                row(3L, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PENDING_LISTING, "39.90"),
                row(4L, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED, "39.90")));

        storeGoodsDomain.upDownEvent(SpuEnum.State.PLATFORM_DOWN, List.of(SPU_ID));

        ArgumentCaptor<StoreGoodsDTO> dtoCaptor = ArgumentCaptor.forClass(StoreGoodsDTO.class);
        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).update(dtoCaptor.capture(), queryCaptor.capture());
        assertEquals(StoreGoodsEnum.State.UNLISTED, dtoCaptor.getValue().getState(), "下架落点");
        assertEquals(StoreGoodsEnum.SubState.PLATFORM_UNLISTED, dtoCaptor.getValue().getSubState(),
                "平台下架子状态");
        assertEquals(List.of(1L, 2L), queryCaptor.getValue().getIdList(), "仅覆盖已上架与渠道商下架行");
    }

    @Test
    @DisplayName("F5 平台重新上架: 仅平台下架行恢复为无原因下架, 不直接上架")
    void shouldRestorePlatformUnlistedToUnlistedOnUp() {
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_UNLISTED, "39.90")));

        storeGoodsDomain.upDownEvent(SpuEnum.State.SALE, List.of(SPU_ID));

        ArgumentCaptor<StoreGoodsDTO> dtoCaptor = ArgumentCaptor.forClass(StoreGoodsDTO.class);
        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).update(dtoCaptor.capture(), queryCaptor.capture());
        assertEquals(StoreGoodsEnum.State.UNLISTED, dtoCaptor.getValue().getState(), "恢复为下架态而非上架");
        assertEquals(StoreGoodsEnum.SubState.NONE, dtoCaptor.getValue().getSubState(), "恢复为无原因下架");
        assertEquals(List.of(SPU_DISTRIBUTION_ID), queryCaptor.getValue().getIdList(),
                "只恢复平台下架行");
    }

    @Test
    @DisplayName("F5 平台重新上架: 空商品列表直接返回")
    void shouldSkipUpWhenSpuIdListEmpty() {
        storeGoodsDomain.upDownEvent(SpuEnum.State.SALE, Collections.emptyList());

        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("F5 平台门店上架: 记录不存在与商品已平台下架均拒绝")
    void shouldValidateBeforePlatformStoreListed() {
        when(storeGoodsRepository.detail(any())).thenReturn(null);
        assertTrue(assertThrows(BusinessException.class, () -> storeGoodsDomain.platformStoreListed(SPU_DISTRIBUTION_ID))
                .getMessage().contains("商品不存在"));

        when(storeGoodsRepository.detail(any())).thenReturn(
                row(SPU_DISTRIBUTION_ID, StoreGoodsEnum.Type.SPU, StoreGoodsEnum.State.UNLISTED,
                        StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED, "39.90"));
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setState(SpuEnum.State.PLATFORM_DOWN);
        when(goodsApi.spu(SPU_ID)).thenReturn(spu);
        assertTrue(assertThrows(BusinessException.class, () -> storeGoodsDomain.platformStoreListed(SPU_DISTRIBUTION_ID))
                .getMessage().contains("商品已平台下架"));
        verify(storeGoodsRepository, never()).platformStoreListed(any());

        spu.setState(SpuEnum.State.SALE);
        storeGoodsDomain.platformStoreListed(SPU_DISTRIBUTION_ID);
        verify(storeGoodsRepository).platformStoreListed(SPU_DISTRIBUTION_ID);
    }

    /**
     * 组装上下架入参
     *
     * @param state 目标状态
     * @return 上下架入参
     */
    private static GoodsStateAlterReq stateReq(StoreGoodsEnum.State state) {
        GoodsStateAlterReq req = new GoodsStateAlterReq();
        req.setChannelId(CHANNEL_ID);
        req.setState(state == null ? null : state.getCode());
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
        req.setUpdateReqs(List.of(updateReqs));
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
     * 桩: 商品在售状态查询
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
