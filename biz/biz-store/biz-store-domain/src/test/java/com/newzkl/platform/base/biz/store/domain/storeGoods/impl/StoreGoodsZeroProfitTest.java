package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreEventApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.vo.DistributionGoodsInfoVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StoreGoodsZeroProfitTest {
    private static final long CHANNEL = 31L;
    private static final long SPU = 71L;
    private static final long MARKET = 91L;
    private static final Money PLATFORM_PRICE = Money.of("9.80");

    @Mock private StoreGoodsRepository repository;
    @Mock private GoodsApi goodsApi;
    @Mock private MarketApi marketApi;
    @Mock private StoreEventApi storeEventApi;
    @InjectMocks private StoreGoodsDomainImpl domain;
    @Captor private ArgumentCaptor<List<StoreGoodsDTO>> children;
    @Captor private ArgumentCaptor<StoreGoodsDTO> parent;

    @Test
    void ownGoodsUseEachMarketSalePriceAndSkipOffShelfSku() {
        marketGoods();
        ApiSkuVO unavailable = new ApiSkuVO();
        unavailable.setId(12L);
        unavailable.setSalesStatus(PalletGoodsEnum.OutState.OFF_SHELF);
        when(goodsApi.skuList(SPU)).thenReturn(List.of(unavailable));
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));

        domain.goodsDistributionZeroProfit(CHANNEL, SPU, null);

        verify(repository).save(parent.capture());
        verify(repository).batchSave(children.capture());
        assertVoucher(parent.getValue(), 0L, Money.of("5.10"));
        assertThat(children.getValue()).singleElement().satisfies(row -> {
            assertVoucher(row, 11L, Money.of("6.20"));
            assertThat(row.getGoodsId()).isEqualTo(parent.getValue().getId()).isNotNull();
        });
    }

    @Test
    void emptySkuPricesUseLegacyPlatformPriceForParentAndEverySku() {
        marketGoods();
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE, Map.of());
        verify(repository).save(parent.capture());
        verify(repository).batchSave(children.capture());
        assertVoucher(parent.getValue(), 0L, Money.of("9.80"));
        assertThat(children.getValue()).hasSize(2);
        assertVoucher(children.getValue().getFirst(), 11L, Money.of("9.80"));
        assertVoucher(children.getValue().getLast(), 12L, Money.of("9.80"));
    }

    @Test
    void authorizedSkuPricesOverrideLegacyPriceForEveryChild() {
        marketGoods();
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE,
                Map.of(11L, Money.of("9.20"), 12L, Money.of("10.80")));
        verify(repository).save(parent.capture());
        verify(repository).batchSave(children.capture());
        assertVoucher(parent.getValue(), 0L, Money.of("9.80"));
        assertVoucher(children.getValue().getFirst(), 11L, Money.of("9.20"));
        assertVoucher(children.getValue().getLast(), 12L, Money.of("10.80"));
    }

    @Test
    void mapOnlyUsesLowestActivePriceForParentAndSkipsOffShelfSku() {
        marketGoods();
        ApiSkuVO unavailable = new ApiSkuVO();
        unavailable.setId(12L);
        unavailable.setSalesStatus(PalletGoodsEnum.OutState.OFF_SHELF);
        when(goodsApi.skuList(SPU)).thenReturn(List.of(unavailable));
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        domain.goodsDistributionZeroProfit(CHANNEL, SPU, null, Map.of(11L, Money.of("9.20")));
        verify(repository).save(parent.capture());
        verify(repository).batchSave(children.capture());
        assertVoucher(parent.getValue(), 0L, Money.of("9.20"));
        assertThat(children.getValue()).singleElement().satisfies(row -> assertVoucher(row, 11L, Money.of("9.20")));
    }

    @Test
    void missingOrInvalidSkuPriceRejectsBeforeAnyWriteEvenWithLegacyPrice() {
        marketGoods();
        Map<Long, Money> prices = new java.util.HashMap<>();
        prices.put(11L, Money.of("9.20"));
        assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE, prices))
                .isInstanceOf(BusinessException.class);
        for (Money invalid : new Money[]{null, Money.ZERO, Money.of("-0.01")}) {
            prices.put(12L, invalid);
            assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE, prices))
                    .isInstanceOf(BusinessException.class);
        }
        verifyNoInteractions(repository);
    }

    @Test
    void retryRefreshesChangedSkuAndAddsMissingSkuAtItsOwnPrice() {
        marketGoods();
        when(repository.queryDistributionsList(any())).thenReturn(List.of(existing(0L, Money.of("9.80")), existing(11L, Money.of("6.20"))));
        when(repository.update(any(), any())).thenReturn(1);
        domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE,
                Map.of(11L, Money.of("9.20"), 12L, Money.of("10.80")));
        verify(repository).update(parent.capture(), any());
        assertThat(parent.getValue().getSupplierPrice()).isEqualTo(Money.of("9.20"));
        assertThat(parent.getValue().getSellPrice()).isEqualTo(Money.of("9.20"));
        verify(repository).batchSave(children.capture());
        assertThat(children.getValue()).singleElement().satisfies(row -> assertVoucher(row, 12L, Money.of("10.80")));
    }

    @Test
    void retryUpdatesOnlyStalePricesAndAddsMissingSkuUnderExistingParent() {
        marketGoods();
        when(repository.queryDistributionsList(any())).thenReturn(List.of(existing(0L, Money.of("5.10")), existing(11L, Money.of("6.20"))));
        when(repository.update(any(), any())).thenReturn(1);
        domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE);
        verify(repository, never()).save(any());
        ArgumentCaptor<StoreGoodsQuery> conditions = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(repository, times(2)).update(parent.capture(), conditions.capture());
        assertThat(conditions.getAllValues()).extracting(StoreGoodsQuery::getIdList)
                .containsExactlyInAnyOrder(List.of(100L), List.of(111L));
        assertThat(conditions.getAllValues()).allSatisfy(query -> {
            assertThat(query.getStateList()).containsExactly(StoreGoodsEnum.State.UNLISTED);
            assertThat(query.getSubStateList()).containsExactly(StoreGoodsEnum.SubState.PENDING_LISTING);
        });
        assertThat(parent.getAllValues()).allSatisfy(update -> {
            assertThat(update.getSellPrice()).isEqualTo(PLATFORM_PRICE);
            assertThat(update.getSupplierPrice()).isEqualTo(PLATFORM_PRICE);
            assertThat(update.getState()).isNull();
            assertThat(update.getSubState()).isNull();
            assertThat(update.getUnitPrice()).isNull();
        });
        verify(repository).batchSave(children.capture());
        assertThat(children.getValue()).singleElement().satisfies(row -> {
            assertVoucher(row, 12L, Money.of("9.80"));
            assertThat(row.getGoodsId()).isEqualTo(100L);
        });
    }

    @Test
    void unchangedRetryDoesNotWrite() {
        marketGoods();
        when(repository.queryDistributionsList(any())).thenReturn(List.of(
                existing(0L, Money.of("5.10")), existing(11L, Money.of("6.20")), existing(12L, Money.of("7.40"))));
        domain.goodsDistributionZeroProfit(CHANNEL, SPU, null);
        verify(repository).queryDistributionsList(any());
        verifyNoMoreInteractions(repository);
    }

    @ParameterizedTest
    @EnumSource(value = StoreGoodsEnum.SubState.class, mode = EnumSource.Mode.EXCLUDE, names = "PENDING_LISTING")
    void blockedOrNonPendingRowsAreNeverRepricedOrExtended(StoreGoodsEnum.SubState subState) {
        StoreGoodsDTO child = existing(11L, Money.of("6.20"));
        child.setSubState(subState);
        assertProtected(existing(0L, Money.of("5.10")), child);
    }

    @Test
    void listedStoreIsProtected() {
        StoreGoodsDTO row = existing(0L, Money.of("5.10"));
        row.setState(StoreGoodsEnum.State.LISTED);
        assertProtected(row);
    }

    @Test
    void pendingStoreWithRetailMarginIsProtected() {
        StoreGoodsDTO row = existing(11L, Money.of("6.20"));
        row.setSellPrice(Money.of("8.00"));
        assertProtected(existing(0L, Money.of("5.10")), row);
    }

    @Test
    void ordinaryStoreAtCostIsProtected() {
        StoreGoodsDTO row = existing(0L, Money.of("5.10"));
        row.setUpTime(LocalDateTime.now());
        assertProtected(row);
    }

    @Test
    void missingMarketOrOffShelfSpuCannotCreateVoucher() {
        assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, null))
                .isInstanceOf(BusinessException.class);
        marketGoods().setState(SpuEnum.State.DOWN);
        assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void nonPositivePlatformPriceCannotFallBackToOwnPrice() {
        assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, Money.ZERO))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, Money.of("-0.01")))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(repository, marketApi, goodsApi);
    }

    @Test
    void changedMarketIsRefreshedEvenWhenPriceIsUnchanged() {
        marketGoods();
        StoreGoodsDTO old = existing(0L, Money.of("5.10"));
        old.setMarketId(81L);
        when(repository.queryDistributionsList(any())).thenReturn(List.of(old, existing(11L, Money.of("6.20")), existing(12L, Money.of("7.40"))));
        when(repository.update(any(), any())).thenReturn(1);
        domain.goodsDistributionZeroProfit(CHANNEL, SPU, null);
        verify(repository).update(parent.capture(), any());
        assertThat(parent.getValue().getMarketId()).isEqualTo(MARKET);
        verify(repository, never()).batchSave(any());
    }

    @Test
    void concurrentStateOrPriceChangeStopsSkuCreation() {
        marketGoods();
        when(repository.queryDistributionsList(any())).thenReturn(List.of(existing(0L, Money.of("5.10"))));
        assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE))
                .isInstanceOf(BusinessException.class);
        ArgumentCaptor<StoreGoodsQuery> condition = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(repository).update(any(), condition.capture());
        assertThat(condition.getValue().getSellPrice()).containsExactly(Money.of("5.10"), Money.of("5.10"));
        assertThat(condition.getValue().getSupplierPrice()).containsExactly(Money.of("5.10"), Money.of("5.10"));
        verify(repository, never()).batchSave(any());
    }

    @Test
    void genericSnapshotCannotReplacePlatformPriceOrAddUnpricedVoucherSku() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setSalePrice(Money.of("5.10"));
        when(goodsApi.spu(SPU)).thenReturn(spu);
        ApiSkuVO sku = new ApiSkuVO();
        sku.setId(11L);
        sku.setSalePrice(Money.of("6.20"));
        ApiSkuVO added = new ApiSkuVO();
        added.setId(12L);
        added.setSalePrice(Money.of("7.40"));
        when(goodsApi.skuList(SPU)).thenReturn(List.of(sku, added));
        StoreGoodsDTO shop = existing(0L, Money.of("9.80"));
        shop.setId(200L);
        shop.setGoodsId(200L);
        shop.setChannelId(32L);
        shop.setStoreId(32L);
        shop.setUpTime(LocalDateTime.now());
        when(repository.queryDistributionsList(any())).thenReturn(List.of(existing(0L, Money.of("9.80")), existing(11L, Money.of("9.80")), shop));

        assertThat(domain.refreshSnapshot(SPU)).isEqualTo(3);

        verify(repository).batchUpdateStoreGoods(children.capture());
        assertThat(children.getValue()).singleElement().satisfies(update -> {
            assertThat(update.getId()).isEqualTo(200L);
            assertThat(update.getSupplierPrice()).isEqualTo(Money.of("5.10"));
        });
        verify(repository).batchSave(children.capture());
        assertThat(children.getValue()).hasSize(2).allSatisfy(row -> {
            assertThat(row.getGoodsId()).isEqualTo(200L);
            assertThat(row.getSellPrice()).isNull();
        });
    }

    @Test
    void voucherOnlySnapshotSkipsWritesThenOwnRetryRepricesAndCompletesSkus() {
        marketGoods();
        when(repository.queryDistributionsList(any())).thenReturn(List.of(existing(0L, Money.of("4.10")), existing(11L, Money.of("4.20"))));
        assertThat(domain.refreshSnapshot(SPU)).isZero();
        verify(repository).queryDistributionsList(any());
        verifyNoMoreInteractions(repository);

        when(repository.update(any(), any())).thenReturn(1);
        domain.goodsDistributionZeroProfit(CHANNEL, SPU, null);
        ArgumentCaptor<StoreGoodsQuery> queries = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(repository, times(2)).queryDistributionsList(queries.capture());
        StoreGoodsQuery scope = queries.getValue();
        assertThat(scope.getSpuIdList()).containsExactly(SPU);
        assertThat(scope.getStoreIds()).containsExactly(CHANNEL);
        assertThat(scope.getChannelId()).isEqualTo(CHANNEL);
        assertThat(scope.getStateList()).isNullOrEmpty();
        assertThat(scope.getSubStateList()).isNullOrEmpty();
        verify(repository, times(2)).update(parent.capture(), any());
        assertThat(parent.getAllValues()).extracting(StoreGoodsDTO::getSellPrice)
                .containsExactly(Money.of("5.10"), Money.of("6.20"));
        assertThat(parent.getAllValues()).allSatisfy(update ->
                assertThat(update.getSupplierPrice()).isEqualTo(update.getSellPrice()));
        verify(repository).batchSave(children.capture());
        assertThat(children.getValue()).singleElement().satisfies(row -> assertVoucher(row, 12L, Money.of("7.40")));
    }

    @Test
    void copiedShopSharingSourceGoodsIdStillGetsItsOwnSnapshot() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setSalePrice(Money.of("5.10"));
        when(goodsApi.spu(SPU)).thenReturn(spu);
        StoreGoodsDTO copy = existing(0L, Money.of("9.80"));
        copy.setId(300L);
        copy.setChannelId(32L);
        copy.setStoreId(32L);
        when(repository.queryDistributionsList(any())).thenReturn(List.of(existing(0L, Money.of("9.80")), copy));
        assertThat(domain.refreshSnapshot(SPU)).isOne();
        verify(repository).batchUpdateStoreGoods(children.capture());
        assertThat(children.getValue()).singleElement().satisfies(row -> {
            assertThat(row.getId()).isEqualTo(300L);
            assertThat(row.getSupplierPrice()).isEqualTo(Money.of("5.10"));
        });
    }

    @Test
    void blockedParentPreventsAddingAnyNewSkus() {
        StoreGoodsDTO blocked = existing(0L, Money.of("5.10"));
        blocked.setSubState(StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED);
        assertProtected(blocked);
    }

    @Test
    void missingMarketIdOrMissingOwnPriceIsRejectedBeforeWriting() {
        marketGoods();
        DistributionGoodsInfoVO info = snapshot(0L, Money.of("5.10"));
        info.setMarketId(null);
        when(marketApi.queryGoodsDistribution(CHANNEL, SPU)).thenReturn(List.of(info));
        assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE))
                .isInstanceOf(BusinessException.class);
        info.setMarketId(MARKET);
        info.setSellPrice(null);
        assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, null))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void copiedTemplateAtCostIsProtected() {
        StoreGoodsDTO row = existing(0L, Money.of("5.10"));
        row.setGoodsId(300L);
        assertProtected(row);
    }

    @Test
    void ordinaryDistributionKeepsZeroRetailPrice() {
        marketGoods();
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        domain.goodsDistribution(CHANNEL, SPU);
        verify(repository).save(parent.capture());
        assertThat(parent.getValue().getSupplierPrice()).isEqualTo(Money.of("5.10"));
        assertThat(parent.getValue().getSellPrice()).isEqualTo(Money.ZERO);
        assertThat(parent.getValue().getUpTime()).isNotNull();
    }

    @Test
    void templateStillBypassesMarketAndDoesNotSetRetailPrice() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU);
        spu.setSalePrice(Money.of("5.10"));
        when(goodsApi.spu(SPU)).thenReturn(spu);
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        domain.goodsDistributionIgnoreScope(CHANNEL, SPU);
        verifyNoInteractions(marketApi);
        verify(repository).save(parent.capture());
        assertThat(parent.getValue().getSellPrice()).isEqualTo(Money.ZERO);
        assertThat(parent.getValue().getSupplierPrice()).isEqualTo(Money.of("5.10"));
    }

    @Test
    void purchaseSelectionRequiresOwnVoucherParentWithRealMarket() {
        StoreGoodsDTO voucher = existing(0L, Money.of("5.10"));
        StoreGoodsDTO shop = existing(0L, Money.of("5.10"));
        shop.setSpuId(72L);
        shop.setStoreId(32L);
        StoreGoodsDTO unbound = existing(0L, Money.of("5.10"));
        unbound.setSpuId(73L);
        unbound.setMarketId(null);
        StoreGoodsDTO listed = existing(0L, Money.of("5.10"));
        listed.setSpuId(74L);
        listed.setState(StoreGoodsEnum.State.LISTED);
        when(repository.queryDistributionsList(any())).thenReturn(List.of(voucher, shop, unbound, listed));
        List<Long> candidates = List.of(SPU, 72L, 73L, 74L);
        assertThat(domain.purchaseVoucherSpuIds(CHANNEL, candidates)).containsExactly(SPU);
        verify(repository).queryDistributionsList(argThat(q -> q.getStoreIds().equals(List.of(CHANNEL))
                && q.getChannelId().equals(CHANNEL) && q.getSpuIdList().equals(candidates)
                && q.getDataType() == StoreGoodsEnum.Type.SPU));
    }

    private void assertProtected(StoreGoodsDTO... rows) {
        marketGoods();
        when(repository.queryDistributionsList(any())).thenReturn(List.of(rows));
        assertThatThrownBy(() -> domain.goodsDistributionZeroProfit(CHANNEL, SPU, PLATFORM_PRICE))
                .isInstanceOf(BusinessException.class);
        verify(repository).queryDistributionsList(any());
        verifyNoMoreInteractions(repository);
    }

    private ApiSpuVO marketGoods() {
        when(marketApi.queryGoodsDistribution(CHANNEL, SPU)).thenReturn(List.of(
                snapshot(0L, Money.of("5.10")), snapshot(11L, Money.of("6.20")), snapshot(12L, Money.of("7.40"))));
        ApiSpuVO spu = new ApiSpuVO();
        spu.setState(SpuEnum.State.SALE);
        when(goodsApi.spu(SPU)).thenReturn(spu);
        return spu;
    }

    private static DistributionGoodsInfoVO snapshot(long skuId, Money price) {
        DistributionGoodsInfoVO info = new DistributionGoodsInfoVO();
        info.setSpuId(SPU);
        info.setSkuId(skuId);
        info.setMarketId(MARKET);
        info.setSellPrice(price);
        info.setUnitPrice(Money.of("20.00"));
        return info;
    }

    private static StoreGoodsDTO existing(long skuId, Money price) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setId(100L + skuId);
        row.setGoodsId(100L);
        row.setSpuId(SPU);
        row.setSkuId(skuId);
        row.setChannelId(CHANNEL);
        row.setStoreId(CHANNEL);
        row.setSource(StoreGoodsEnum.Source.GOODS_DISTRIBUTION);
        row.setDataType(skuId == 0 ? StoreGoodsEnum.Type.SPU : StoreGoodsEnum.Type.SKU);
        row.setMarketId(MARKET);
        row.setState(StoreGoodsEnum.State.UNLISTED);
        row.setSubState(StoreGoodsEnum.SubState.PENDING_LISTING);
        row.setSupplierPrice(price);
        row.setSellPrice(price);
        return row;
    }

    private static void assertVoucher(StoreGoodsDTO row, long skuId, Money price) {
        assertThat(row.getSkuId()).isEqualTo(skuId);
        assertThat(row.getStoreId()).isEqualTo(CHANNEL);
        assertThat(row.getChannelId()).isEqualTo(CHANNEL);
        assertThat(row.getMarketId()).isEqualTo(MARKET);
        assertThat(row.getSupplierPrice()).isEqualTo(price);
        assertThat(row.getSellPrice()).isEqualTo(price);
        assertThat(row.getUnitPrice()).isEqualTo(Money.of("20.00"));
        assertThat(row.getState()).isEqualTo(StoreGoodsEnum.State.UNLISTED);
        assertThat(row.getSubState()).isEqualTo(StoreGoodsEnum.SubState.PENDING_LISTING);
        assertThat(row.getUpTime()).isNull();
    }
}
