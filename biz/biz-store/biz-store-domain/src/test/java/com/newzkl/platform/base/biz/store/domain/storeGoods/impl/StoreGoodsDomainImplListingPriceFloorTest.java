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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 渠道上架售价不低于采购价校验测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("渠道上架售价下限")
class StoreGoodsDomainImplListingPriceFloorTest {

    private static final Long CHANNEL_ID = 2001L;

    private static final Long STORE_ID = 3001L;

    private static final Long SPU_ID = 9001L;

    private static final Long SPU_ROW_ID = 11L;

    private static final Long SKU_ROW_ID_1 = 12L;

    private static final Long SKU_ROW_ID_2 = 13L;

    private static final Long SKU_ID_1 = 101L;

    private static final Long SKU_ID_2 = 102L;

    private static final Long OTHER_SPU_ID = 9002L;

    private static final Long OTHER_STORE_ID = 3002L;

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
        when(channelApi.getStorePermission(CHANNEL_ID)).thenReturn(CommonEnum.YesOrNo.YES);
        when(storeGoodsRepository.update(any(), any())).thenReturn(1);
        stubSpuState();
    }

    @Test
    @DisplayName("批量上架: 全部 SKU 售价不低于采购价允许")
    void shouldAllowBatchListingWhenAllSkuCoverPurchase() {
        List<StoreGoodsDTO> rows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00"),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00"),
                row(SKU_ROW_ID_2, StoreGoodsEnum.Type.SKU, SKU_ID_2, "120.00", "90.00"));
        stubBatchRows(rows);

        storeGoodsDomain.alterGoodsState(batchListingReq(SPU_ROW_ID, SKU_ROW_ID_1, SKU_ROW_ID_2));

        verify(storeGoodsRepository).update(any(), any());
    }

    @Test
    @DisplayName("批量上架: 任一 SKU 售价低于采购价拒绝")
    void shouldRejectBatchListingWhenAnySkuBelowPurchase() {
        List<StoreGoodsDTO> rows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00"),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00"),
                row(SKU_ROW_ID_2, StoreGoodsEnum.Type.SKU, SKU_ID_2, "80.00", "90.00"));
        stubBatchRows(rows);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(batchListingReq(SPU_ROW_ID, SKU_ROW_ID_1, SKU_ROW_ID_2)));

        assertTrue(ex.getMessage().contains("销售价不能低于采购价"), ex.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("售价等于采购价允许上架")
    void shouldAllowEqualPrice() {
        List<StoreGoodsDTO> rows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "90.00", "80.00"),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "90.00", "90.00"));
        stubBatchRows(rows);

        storeGoodsDomain.alterGoodsState(batchListingReq(SPU_ROW_ID, SKU_ROW_ID_1));

        verify(storeGoodsRepository).update(any(), any());
    }

    @Test
    @DisplayName("采购价为 0 拒绝上架")
    void shouldRejectZeroPurchasePrice() {
        List<StoreGoodsDTO> rows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "0"),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "0"));
        stubBatchRows(rows);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(batchListingReq(SPU_ROW_ID, SKU_ROW_ID_1)));

        assertTrue(ex.getMessage().contains("采购价缺失或无效"), ex.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("采购价缺失拒绝上架")
    void shouldRejectMissingPurchasePrice() {
        List<StoreGoodsDTO> rows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", null),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", null));
        stubBatchRows(rows);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(batchListingReq(SPU_ROW_ID, SKU_ROW_ID_1)));

        assertTrue(ex.getMessage().contains("采购价缺失"), ex.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("范围回查到未提交 SKU 低于采购价也拒绝")
    void shouldRejectScopeSkuBelowPurchaseNotSubmitted() {
        StoreGoodsDTO parent = row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00");
        StoreGoodsDTO submittedSku = row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00");
        StoreGoodsDTO hiddenSku = row(SKU_ROW_ID_2, StoreGoodsEnum.Type.SKU, SKU_ID_2, "70.00", "80.00");
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList()))
                .thenReturn(List.of(parent, submittedSku));
        when(storeGoodsRepository.queryDistributionsList(any()))
                .thenReturn(List.of(parent, submittedSku, hiddenSku));

        BusinessException ex = assertThrows(BusinessException.class, () -> storeGoodsDomain.alterGoodsState(
                batchListingReq(SPU_ROW_ID, SKU_ROW_ID_1)));

        assertTrue(ex.getMessage().contains("销售价不能低于采购价"), ex.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("改价并上架: 混入其他 SPU 拒绝")
    void shouldRejectMixedSpuUpdateAgg() {
        StoreGoodsDTO parent = row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00");
        StoreGoodsDTO sku = row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00");
        StoreGoodsDTO otherSpuSku = row(SKU_ROW_ID_2, StoreGoodsEnum.Type.SKU, SKU_ID_2,
                OTHER_SPU_ID, "100.00", "80.00");
        List<StoreGoodsDTO> dbRows = List.of(parent, sku, otherSpuSku);
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(dbRows);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(dbRows);

        StoreGoodsUpdateAggReq req = new StoreGoodsUpdateAggReq();
        req.setChannelId(CHANNEL_ID);
        req.setUpdateReqs(List.of(
                listingUpdate(SPU_ROW_ID, "100.00"),
                listingUpdate(SKU_ROW_ID_1, "100.00"),
                listingUpdate(SKU_ROW_ID_2, "100.00")));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.updateAgg(req));

        assertTrue(ex.getMessage().contains("选品无效或错误的状态"), ex.getMessage());
        verify(storeGoodsRepository, never()).batchUpdateStoreGoods(anyList());
    }

    @Test
    @DisplayName("改价并上架: 混入门店拒绝")
    void shouldRejectMixedStoreUpdateAgg() {
        StoreGoodsDTO parent = row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00");
        StoreGoodsDTO otherStoreSku = row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00");
        otherStoreSku.setStoreId(OTHER_STORE_ID);
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList()))
                .thenReturn(List.of(parent, otherStoreSku));
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(parent, otherStoreSku));

        BusinessException ex = assertThrows(BusinessException.class, () -> storeGoodsDomain.updateAgg(
                listingAggReq(SPU_ROW_ID, "100.00", SKU_ROW_ID_1, "100.00")));

        assertTrue(ex.getMessage().contains("选品无效或错误的状态"), ex.getMessage());
        verify(storeGoodsRepository, never()).batchUpdateStoreGoods(anyList());
    }

    @Test
    @DisplayName("纯改价跨 SPU 保持原逻辑")
    void shouldAllowMixedScopePurePriceUpdate() {
        List<StoreGoodsDTO> dbRows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00"),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00"),
                row(SKU_ROW_ID_2, StoreGoodsEnum.Type.SKU, SKU_ID_2, OTHER_SPU_ID, "100.00", "80.00"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(dbRows);

        StoreGoodsUpdateAggReq req = new StoreGoodsUpdateAggReq();
        req.setChannelId(CHANNEL_ID);
        req.setUpdateReqs(List.of(
                purePriceUpdate(SPU_ROW_ID, "90.00"),
                purePriceUpdate(SKU_ROW_ID_1, "90.00"),
                purePriceUpdate(SKU_ROW_ID_2, "90.00")));

        storeGoodsDomain.updateAgg(req);

        verify(storeGoodsRepository).batchUpdateStoreGoods(anyList());
    }

    @Test
    @DisplayName("旧数据 SKU 无 spuId 但 goodsId 指向 SPU 可通过范围判定")
    void shouldAllowLegacySkuWithoutSpuId() {
        StoreGoodsDTO parent = row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00");
        StoreGoodsDTO legacySku = row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00");
        legacySku.setSpuId(null);
        legacySku.setGoodsId(SPU_ID);
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList()))
                .thenReturn(List.of(parent, legacySku));
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of(parent, legacySku));

        storeGoodsDomain.updateAgg(listingAggReq(SPU_ROW_ID, "100.00", SKU_ROW_ID_1, "100.00"));

        verify(storeGoodsRepository).batchUpdateStoreGoods(anyList());
    }

    @Test
    @DisplayName("按商品上架: 任一 SKU 售价低于采购价拒绝")
    void shouldRejectSingleListingWhenAnySkuBelowPurchase() {
        List<StoreGoodsDTO> rows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00"),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "80.00", "90.00"));
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(rows);

        BusinessException ex = assertThrows(BusinessException.class, () -> storeGoodsDomain.alterGoodsState(
                singleListingReq()));

        assertTrue(ex.getMessage().contains("销售价不能低于采购价"), ex.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("改价并上架: 提交价低于采购价拒绝且不改状态")
    void shouldRejectUpdateAggWhenSubmittedPriceBelowPurchase() {
        List<StoreGoodsDTO> dbRows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00"),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(dbRows);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(dbRows);

        BusinessException ex = assertThrows(BusinessException.class, () -> storeGoodsDomain.updateAgg(
                listingAggReq(SPU_ROW_ID, "100.00", SKU_ROW_ID_1, "70.00")));

        assertTrue(ex.getMessage().contains("销售价不能低于采购价"), ex.getMessage());
        verify(storeGoodsRepository, never()).batchUpdateStoreGoods(anyList());
    }

    @Test
    @DisplayName("改价并上架: 提交价不低于采购价保存成功")
    void shouldAllowUpdateAggWhenSubmittedPriceCoversPurchase() {
        List<StoreGoodsDTO> dbRows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00"),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(dbRows);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(dbRows);

        storeGoodsDomain.updateAgg(listingAggReq(SPU_ROW_ID, "90.00", SKU_ROW_ID_1, "90.00"));

        verify(storeGoodsRepository).batchUpdateStoreGoods(anyList());
    }

    @Test
    @DisplayName("无 SKU 行时按父行校验")
    void shouldRejectParentFallbackWhenParentBelowPurchase() {
        List<StoreGoodsDTO> rows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "70.00", "80.00"));
        stubBatchRows(rows);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> storeGoodsDomain.alterGoodsState(batchListingReq(SPU_ROW_ID)));

        assertTrue(ex.getMessage().contains("销售价不能低于采购价"), ex.getMessage());
        verify(storeGoodsRepository, never()).update(any(), any());
    }

    @Test
    @DisplayName("纯改价低于采购价不拦截")
    void shouldAllowPurePriceUpdateBelowPurchase() {
        List<StoreGoodsDTO> dbRows = List.of(
                row(SPU_ROW_ID, StoreGoodsEnum.Type.SPU, null, "100.00", "80.00"),
                row(SKU_ROW_ID_1, StoreGoodsEnum.Type.SKU, SKU_ID_1, "100.00", "80.00"));
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(dbRows.subList(0, 1));

        storeGoodsDomain.updateAgg(purePriceAggReq(SPU_ROW_ID, "70.00"));

        verify(storeGoodsRepository).batchUpdateStoreGoods(anyList());
    }

    private void stubBatchRows(List<StoreGoodsDTO> rows) {
        when(storeGoodsRepository.queryDistributionsByIds(eq(CHANNEL_ID), anyList())).thenReturn(rows);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(rows);
    }

    private void stubSpuState() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setState(SpuEnum.State.SALE);
        when(goodsApi.spuList(anyList())).thenReturn(List.of(spu));
    }

    private static GoodsStateAlterReq batchListingReq(Long... ids) {
        GoodsStateAlterReq req = new GoodsStateAlterReq();
        req.setChannelId(CHANNEL_ID);
        req.setState(StoreGoodsEnum.State.LISTED.getCode());
        req.setIdList(List.of(ids));
        return req;
    }

    private static GoodsStateAlterReq singleListingReq() {
        GoodsStateAlterReq req = new GoodsStateAlterReq();
        req.setChannelId(CHANNEL_ID);
        req.setState(StoreGoodsEnum.State.LISTED.getCode());
        req.setGoodsId(SPU_ROW_ID);
        return req;
    }

    private static StoreGoodsUpdateAggReq listingAggReq(Long parentId, String parentPriceYuan,
                                                        Long skuRowId, String skuPriceYuan) {
        StoreGoodsUpdateAggReq req = new StoreGoodsUpdateAggReq();
        req.setChannelId(CHANNEL_ID);
        DistributionsUpdateReq parent = new DistributionsUpdateReq();
        parent.setId(parentId);
        parent.setGoodsState(StoreGoodsEnum.State.LISTED);
        parent.setSellPrice(Money.of(parentPriceYuan));
        DistributionsUpdateReq sku = new DistributionsUpdateReq();
        sku.setId(skuRowId);
        sku.setGoodsState(StoreGoodsEnum.State.LISTED);
        sku.setSellPrice(Money.of(skuPriceYuan));
        req.setUpdateReqs(List.of(parent, sku));
        return req;
    }

    private static StoreGoodsUpdateAggReq purePriceAggReq(Long id, String sellPriceYuan) {
        StoreGoodsUpdateAggReq req = new StoreGoodsUpdateAggReq();
        req.setChannelId(CHANNEL_ID);
        DistributionsUpdateReq item = new DistributionsUpdateReq();
        item.setId(id);
        item.setSellPrice(Money.of(sellPriceYuan));
        req.setUpdateReqs(List.of(item));
        return req;
    }

    private static StoreGoodsDTO row(Long id, StoreGoodsEnum.Type type, Long skuId,
                                     String sellPriceYuan, String purchasePriceYuan) {
        return row(id, type, skuId, SPU_ID, sellPriceYuan, purchasePriceYuan);
    }

    private static StoreGoodsDTO row(Long id, StoreGoodsEnum.Type type, Long skuId, Long spuId,
                                     String sellPriceYuan, String purchasePriceYuan) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setId(id);
        row.setDataType(type);
        row.setSkuId(skuId);
        row.setState(StoreGoodsEnum.State.UNLISTED);
        row.setSpuId(spuId);
        row.setGoodsId(spuId);
        row.setChannelId(CHANNEL_ID);
        row.setStoreId(STORE_ID);
        row.setSellPrice(Money.of(sellPriceYuan));
        row.setSupplierPrice(purchasePriceYuan == null ? Money.nullVal() : Money.of(purchasePriceYuan));
        return row;
    }

    private static DistributionsUpdateReq listingUpdate(Long id, String sellPriceYuan) {
        DistributionsUpdateReq item = new DistributionsUpdateReq();
        item.setId(id);
        item.setGoodsState(StoreGoodsEnum.State.LISTED);
        item.setSellPrice(Money.of(sellPriceYuan));
        return item;
    }

    private static DistributionsUpdateReq purePriceUpdate(Long id, String sellPriceYuan) {
        DistributionsUpdateReq item = new DistributionsUpdateReq();
        item.setId(id);
        item.setSellPrice(Money.of(sellPriceYuan));
        return item;
    }
}
