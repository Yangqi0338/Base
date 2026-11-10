package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuPurchasePriceUpdateCommand;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuPurchasePriceUpdateCommand.SkuPurchasePriceItem;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.GoodsChangeEvent;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SpuDomainImpl} 平台采购价修改测试
 *
 * <p>覆盖编辑状态范围、部分 SKU 提交、价格下限、上涨标记、事件发布、
 * 派生字段重算、expand 保留与异常传播。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("平台采购价修改")
class SpuDomainImplPurchasePriceUpdateTest {

    private static final Long SPU_ID = 30001L;

    private static final Long SKU_ID_1 = 1L;

    private static final Long SKU_ID_2 = 2L;

    private static final Long SKU_ID_3 = 3L;

    @Mock
    private SpuRepository spuRepository;

    @Mock
    private SpuCategoryRepository spuCategoryRepository;

    @Mock
    private BrandRepository brandRepository;

    @Mock
    private EventApi eventApi;

    @Mock
    private DistributionApi distributionApi;

    @Mock
    private AccountBriefApi accountBriefApi;

    @Mock
    private MaterialVideoApi materialVideoApi;

    @Mock
    private DictApi dictApi;

    private SpuDomainImpl spuDomain;

    @BeforeEach
    void setUp() {
        spuDomain = new SpuDomainImpl(spuRepository, spuCategoryRepository, brandRepository,
                eventApi, distributionApi, accountBriefApi, materialVideoApi, dictApi, null);
        when(spuRepository.skuUpdate(any())).thenReturn(1);
    }

    @Test
    @DisplayName("部分 SKU 改价: 全量重算派生字段并发布上涨事件")
    void shouldUpdatePartialSkuAndRecomputeStatistics() {
        SpuDTO spu = spu(SpuEnum.State.PLATFORM_DOWN, SpuEnum.ChannelType.SELECTION);
        when(spuRepository.detail(SPU_ID)).thenReturn(spu);
        when(spuRepository.skuVOList(any())).thenReturn(List.of(
                sku(SKU_ID_1, 10000L, 8000L, 15000L, 20000L),
                sku(SKU_ID_2, 20000L, 15000L, 26000L, 30000L),
                sku(SKU_ID_3, 30000L, 25000L, 40000L, 50000L)));
        when(spuRepository.spuPurchasePriceEdit(any())).thenReturn(1);

        spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(12000L))));

        ArgumentCaptor<SpuDTO> spuCaptor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuRepository).spuPurchasePriceEdit(spuCaptor.capture());
        SpuDTO saved = spuCaptor.getValue();
        assertEquals(12000L, saved.getSalePrice().getCent(), "SPU 采购价取全量最小");
        assertEquals(12000L, saved.getExpand().getSalePriceBegan().getCent(), "区间起点");
        assertEquals(30000L, saved.getExpand().getSalePriceEnd().getCent(), "区间终点");
        assertEquals(10000L, saved.getMaxProfit().getCent(), "maxProfit 只算不落库");
        assertEquals("supplier-A", saved.getExpand().getAccountName(), "expand 其他字段保留");
        assertEquals("category-A", saved.getExpand().getCategoryName());
        assertEquals("brand-A", saved.getExpand().getBrandName());
        verify(spuRepository).skuUpdate(argThat(sku -> SKU_ID_1.equals(sku.getId())
                && 12000L == sku.getSalePrice().getCent()));
        verify(spuRepository, never()).skuUpdate(argThat(sku -> SKU_ID_2.equals(sku.getId())));
        verify(distributionApi, never()).refreshSnapshot(any());

        ArgumentCaptor<GoodsChangeEvent> eventCaptor = ArgumentCaptor.forClass(GoodsChangeEvent.class);
        verify(eventApi).publishGoodsChange(eventCaptor.capture());
        GoodsChangeEvent event = eventCaptor.getValue();
        assertEquals(SPU_ID, event.getSpuId());
        assertEquals(GoodsChangeEvent.ChangeType.PURCHASE_PRICE.getCode(), event.getChangeType());
        assertTrue(event.getPriceUp(), "新价高于旧价应标记上涨");
        assertEquals(List.of(SKU_ID_1), event.getSkuIdList());
        assertNotNull(event.getChangedAt());
    }

    @Test
    @DisplayName("在售商品允许改价")
    void shouldAllowSaleState() {
        stubSpuWithSkus(SpuEnum.State.SALE);
        when(spuRepository.spuPurchasePriceEdit(any())).thenReturn(1);

        spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(12000L))));

        verify(spuRepository).skuUpdate(any());
        verify(eventApi).publishGoodsChange(any());
    }

    @Test
    @DisplayName("仓库中/初始化状态拒绝改价")
    void shouldRejectStoreAndInitStates() {
        for (SpuEnum.State state : List.of(SpuEnum.State.STORE, SpuEnum.State.INIT)) {
            stubSpuWithSkus(state);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(12000L)))),
                    state.name());

            assertTrue(ex.equalsCode(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR), state.name());
        }
        verify(spuRepository, never()).spuPurchasePriceEdit(any());
        verify(spuRepository, never()).skuUpdate(any());
        verify(eventApi, never()).publishGoodsChange(any());
    }

    @Test
    @DisplayName("外部供应链商品拒绝改价")
    void shouldRejectOutChannelType() {
        when(spuRepository.detail(SPU_ID)).thenReturn(spu(SpuEnum.State.DOWN, SpuEnum.ChannelType.OUT));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(12000L)))));

        assertTrue(ex.equalsCode(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR));
        verify(spuRepository, never()).spuPurchasePriceEdit(any());
        verify(eventApi, never()).publishGoodsChange(any());
    }

    @Test
    @DisplayName("商品不存在拒绝改价")
    void shouldRejectMissingSpu() {
        when(spuRepository.detail(SPU_ID)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(12000L)))));

        assertTrue(ex.equalsCode(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR));
        verify(eventApi, never()).publishGoodsChange(any());
    }

    @Test
    @DisplayName("空 SKU 列表拒绝")
    void shouldRejectEmptySkuList() {
        SpuPurchasePriceUpdateCommand command = new SpuPurchasePriceUpdateCommand();
        command.setSpuId(SPU_ID);
        command.setSkuList(List.of());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.updatePurchasePrice(command));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
    }

    @Test
    @DisplayName("重复 SKU 拒绝")
    void shouldRejectDuplicateSkuId() {
        stubDownSpuWithSkus();

        BusinessException ex = assertThrows(BusinessException.class, () -> spuDomain.updatePurchasePrice(
                command(item(SKU_ID_1, Money.of(12000L)), item(SKU_ID_1, Money.of(13000L)))));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(spuRepository, never()).spuPurchasePriceEdit(any());
        verify(eventApi, never()).publishGoodsChange(any());
    }

    @Test
    @DisplayName("非本商品 SKU 拒绝")
    void shouldRejectForeignSku() {
        stubDownSpuWithSkus();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.updatePurchasePrice(command(item(999L, Money.of(12000L)))));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(spuRepository, never()).spuPurchasePriceEdit(any());
    }

    @Test
    @DisplayName("空/零/负价格拒绝")
    void shouldRejectNonPositivePrice() {
        stubDownSpuWithSkus();

        for (Money price : List.of(Money.of(-1L), Money.ZERO)) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, price))));
            assertTrue(ex.equalsCode(BaseErrorCode.PARAM), String.valueOf(price));
        }

        for (Money price : Arrays.asList(null, Money.nullVal())) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, price))));
            assertTrue(ex.equalsCode(BaseErrorCode.PARAM), "空采购价应拒绝");
        }
        verify(spuRepository, never()).spuPurchasePriceEdit(any());
    }

    @Test
    @DisplayName("采购价低于供货价拒绝")
    void shouldRejectPriceBelowSupply() {
        stubDownSpuWithSkus();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(7999L)))));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(spuRepository, never()).spuPurchasePriceEdit(any());
    }

    @Test
    @DisplayName("采购价等于供货价允许且不标记上涨")
    void shouldAllowPriceEqualToSupply() {
        stubDownSpuWithSkus();
        when(spuRepository.spuPurchasePriceEdit(any())).thenReturn(1);

        spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(8000L))));

        verify(spuRepository).skuUpdate(argThat(sku -> SKU_ID_1.equals(sku.getId())
                && 8000L == sku.getSalePrice().getCent()));
        ArgumentCaptor<GoodsChangeEvent> eventCaptor = ArgumentCaptor.forClass(GoodsChangeEvent.class);
        verify(eventApi).publishGoodsChange(eventCaptor.capture());
        assertFalse(eventCaptor.getValue().getPriceUp(), "新价低于旧价不应标记上涨");
    }

    @Test
    @DisplayName("任一 SKU 上涨即标记上涨")
    void shouldMarkPriceUpWhenAnySkuIncreases() {
        stubDownSpuWithSkus();
        when(spuRepository.spuPurchasePriceEdit(any())).thenReturn(1);

        spuDomain.updatePurchasePrice(command(
                item(SKU_ID_1, Money.of(9000L)),
                item(SKU_ID_2, Money.of(21000L))));

        ArgumentCaptor<GoodsChangeEvent> eventCaptor = ArgumentCaptor.forClass(GoodsChangeEvent.class);
        verify(eventApi).publishGoodsChange(eventCaptor.capture());
        assertTrue(eventCaptor.getValue().getPriceUp());
        assertEquals(List.of(SKU_ID_1, SKU_ID_2), eventCaptor.getValue().getSkuIdList());
    }

    @Test
    @DisplayName("全部 SKU 持平或下降不标记上涨")
    void shouldNotMarkPriceUpWhenNoSkuIncreases() {
        stubDownSpuWithSkus();
        when(spuRepository.spuPurchasePriceEdit(any())).thenReturn(1);

        spuDomain.updatePurchasePrice(command(
                item(SKU_ID_1, Money.of(10000L)),
                item(SKU_ID_2, Money.of(19000L))));

        ArgumentCaptor<GoodsChangeEvent> eventCaptor = ArgumentCaptor.forClass(GoodsChangeEvent.class);
        verify(eventApi).publishGoodsChange(eventCaptor.capture());
        assertFalse(eventCaptor.getValue().getPriceUp());
    }

    @Test
    @DisplayName("供货价缺失拒绝")
    void shouldRejectMissingSupplyPrice() {
        SpuDTO spu = spu(SpuEnum.State.DOWN, SpuEnum.ChannelType.SELECTION);
        when(spuRepository.detail(SPU_ID)).thenReturn(spu);
        when(spuRepository.skuVOList(any())).thenReturn(List.of(
                sku(SKU_ID_1, 10000L, null, 15000L, 20000L)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(12000L)))));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(spuRepository, never()).spuPurchasePriceEdit(any());
    }

    @Test
    @DisplayName("条件更新未命中返回 1104 且不写 SKU/事件")
    void shouldRejectWhenConditionalUpdateMisses() {
        stubDownSpuWithSkus();
        when(spuRepository.spuPurchasePriceEdit(any())).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(12000L)))));

        assertTrue(ex.equalsCode(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR));
        verify(spuRepository, never()).skuUpdate(any());
        verify(eventApi, never()).publishGoodsChange(any());
    }

    @Test
    @DisplayName("SKU 并发消失时拒绝且不发布事件")
    void shouldRejectWhenSkuDisappears() {
        stubDownSpuWithSkus();
        when(spuRepository.spuPurchasePriceEdit(any())).thenReturn(1);
        when(spuRepository.skuUpdate(any())).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(12000L)))));

        assertTrue(ex.equalsCode(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR));
        verify(eventApi, never()).publishGoodsChange(any());
    }

    @Test
    @DisplayName("事件发布失败异常向上传播")
    void shouldPropagateEventFailure() {
        stubDownSpuWithSkus();
        when(spuRepository.spuPurchasePriceEdit(any())).thenReturn(1);
        doThrow(new RuntimeException("mq down")).when(eventApi).publishGoodsChange(any());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> spuDomain.updatePurchasePrice(command(item(SKU_ID_1, Money.of(12000L)))));

        assertEquals("mq down", ex.getMessage());
        verify(spuRepository).skuUpdate(any());
    }

    @Test
    @DisplayName("领域方法声明事务回滚")
    void shouldDeclareRollbackTransaction() throws NoSuchMethodException {
        Transactional transactional = SpuDomainImpl.class
                .getMethod("updatePurchasePrice", SpuPurchasePriceUpdateCommand.class)
                .getAnnotation(Transactional.class);

        assertNotNull(transactional);
        assertTrue(List.of(transactional.rollbackFor()).contains(Exception.class));
    }

    private void stubDownSpuWithSkus() {
        stubSpuWithSkus(SpuEnum.State.DOWN);
    }

    private void stubSpuWithSkus(SpuEnum.State state) {
        when(spuRepository.detail(SPU_ID)).thenReturn(spu(state, SpuEnum.ChannelType.SELECTION));
        when(spuRepository.skuVOList(any())).thenReturn(List.of(
                sku(SKU_ID_1, 10000L, 8000L, 15000L, 20000L),
                sku(SKU_ID_2, 20000L, 15000L, 26000L, 30000L),
                sku(SKU_ID_3, 30000L, 25000L, 40000L, 50000L)));
    }

    private static SpuDTO spu(SpuEnum.State state, SpuEnum.ChannelType channelType) {
        SpuDTO spu = new SpuDTO();
        spu.setId(SPU_ID);
        spu.setState(state);
        spu.setChannelType(channelType);
        spu.getExpand().setAccountName("supplier-A");
        spu.getExpand().setCategoryName("category-A");
        spu.getExpand().setBrandName("brand-A");
        return spu;
    }

    private static SkuDTO sku(Long id, Long salePriceCent, Long supplyPriceCent,
                              Long marketPriceCent, Long unitPriceCent) {
        SkuDTO sku = new SkuDTO();
        sku.setId(id);
        sku.setSpuId(SPU_ID);
        sku.setSalePrice(Money.of(salePriceCent));
        sku.setSupplyPrice(supplyPriceCent == null ? Money.nullVal() : Money.of(supplyPriceCent));
        sku.setMarketPrice(Money.of(marketPriceCent));
        sku.setUnitPrice(Money.of(unitPriceCent));
        return sku;
    }

    private static SpuPurchasePriceUpdateCommand command(SkuPurchasePriceItem... items) {
        SpuPurchasePriceUpdateCommand command = new SpuPurchasePriceUpdateCommand();
        command.setSpuId(SPU_ID);
        command.setSkuList(List.of(items));
        return command;
    }

    private static SkuPurchasePriceItem item(Long skuId, Money salePrice) {
        SkuPurchasePriceItem item = new SkuPurchasePriceItem();
        item.setSkuId(skuId);
        item.setSalePrice(salePrice);
        return item;
    }
}
