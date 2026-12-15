package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsRecordProcessor;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsStrategy;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuChannelSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 外部商品重新上架门禁测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("外部商品重新上架门禁")
class SpuDomainImplThirdPartyUpTest {

    private static final Long SPU_ID = 10L;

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
    @Mock
    private ThirdPartyGoodsRecordProcessor goodsProcessor;
    @Mock
    private ThirdPartyGoodsStrategy goodsPalletApi;

    private SpuDomainImpl spuDomain;

    @BeforeEach
    void setUp() {
        spuDomain = new SpuDomainImpl(spuRepository, spuCategoryRepository, brandRepository,
                eventApi, distributionApi, accountBriefApi, materialVideoApi, dictApi, goodsProcessor);
    }

    @Test
    @DisplayName("刷新成功且采购价大于供货价允许上架")
    void allowsListingWhenPricePasses() {
        stubOutSpu(Money.of(5000));
        when(goodsProcessor.requireStrategy(PlatformTypeEnum.HUI_DING_HUO)).thenReturn(goodsPalletApi);
        when(goodsPalletApi.getProductById("hdh-1")).thenReturn(snapshot(Money.of(3300)));
        when(spuRepository.skuVOList(any())).thenReturn(List.of(sku(Money.of(5000), Money.of(3300))));

        spuDomain.spuUp(CommonEnum.YesOrNo.YES, List.of(SPU_ID));

        verify(goodsPalletApi).getProductById("hdh-1");
        verify(distributionApi).up(List.of(SPU_ID));
    }

    @Test
    @DisplayName("采购价等于供货价拒绝上架")
    void rejectsListingWhenPriceEquals() {
        stubOutSpu(Money.of(3300));
        when(goodsProcessor.requireStrategy(PlatformTypeEnum.HUI_DING_HUO)).thenReturn(goodsPalletApi);
        when(goodsPalletApi.getProductById("hdh-1")).thenReturn(snapshot(Money.of(3300)));
        when(spuRepository.skuVOList(any())).thenReturn(List.of(sku(Money.of(3300), Money.of(3300))));

        assertThrows(BusinessException.class,
                () -> spuDomain.spuUp(CommonEnum.YesOrNo.YES, List.of(SPU_ID)));
        verify(spuRepository, never()).editStateById(any(), any());
    }

    @Test
    @DisplayName("刷新失败拒绝上架")
    void rejectsListingWhenRefreshFails() {
        stubOutSpu(Money.of(5000));
        when(goodsProcessor.requireStrategy(PlatformTypeEnum.HUI_DING_HUO)).thenReturn(goodsPalletApi);
        when(goodsPalletApi.getProductById("hdh-1")).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> spuDomain.spuUp(CommonEnum.YesOrNo.YES, List.of(SPU_ID)));
        verify(spuRepository, never()).editStateById(any(), any());
    }

    @Test
    void rejectsSnapshotFromAnotherProduct() {
        stubOutSpu(Money.of(5000));
        when(goodsProcessor.requireStrategy(PlatformTypeEnum.HUI_DING_HUO)).thenReturn(goodsPalletApi);
        ThirdPartyGoodsSnapshotDTO other = snapshot(Money.of(3300));
        other.setOutSpuId("other");
        when(goodsPalletApi.getProductById("hdh-1")).thenReturn(other);
        assertThrows(BusinessException.class, () -> spuDomain.spuUp(CommonEnum.YesOrNo.YES, List.of(SPU_ID)));
        verify(spuRepository, never()).spuUpdate(any());
        verify(spuRepository, never()).editStateById(any(), any());
    }

    private void stubOutSpu(Money salePrice) {
        SpuDTO spu = new SpuDTO();
        spu.setId(SPU_ID);
        spu.setChannelType(SpuEnum.ChannelType.OUT);
        spu.setOutSpuId("hdh-1");
        spu.setPlatformType(PlatformTypeEnum.HUI_DING_HUO);
        spu.setState(SpuEnum.State.PLATFORM_DOWN);
        spu.setSalePrice(salePrice);
        spu.setExpand(new SpuExpandVO());
        spu.setSpuSaleAttributeList(List.of());
        spu.setSpuParamAttributeList(List.of());
        when(spuRepository.spuList(any(SpuQuery.class), eq(SpuDTO.class))).thenReturn(List.of(spu));
        org.mockito.Mockito.lenient().when(spuRepository.spuId(SpuEnum.ChannelType.OUT, "hdh-1", PlatformTypeEnum.HUI_DING_HUO)).thenReturn(SPU_ID);
        org.mockito.Mockito.lenient().when(spuRepository.detail(SPU_ID)).thenReturn(spu);
    }

    private SkuDTO sku(Money salePrice, Money supplyPrice) {
        SkuDTO sku = new SkuDTO();
        sku.setId(100L);
        sku.setSpuId(SPU_ID);
        sku.setOutSkuId("sku-1");
        sku.setSalePrice(salePrice);
        sku.setSupplyPrice(supplyPrice);
        SkuExpandVO expand = new SkuExpandVO();
        expand.setChannelType("1101");
        expand.setSalesStatus(PalletGoodsEnum.OutState.ON_SHELF);
        sku.setExpand(expand);
        return sku;
    }

    private ThirdPartyGoodsSnapshotDTO snapshot(Money supplyPrice) {
        ThirdPartyGoodsSnapshotDTO snapshot = new ThirdPartyGoodsSnapshotDTO();
        snapshot.setOutSpuId("hdh-1");
        snapshot.setPlatformType(PlatformTypeEnum.HUI_DING_HUO);
        snapshot.setOutState(PalletGoodsEnum.OutState.ON_SHELF);
        ThirdPartySkuSnapshotDTO sku = new ThirdPartySkuSnapshotDTO();
        sku.setOutSkuId("sku-1");
        ThirdPartySkuChannelSnapshotDTO channel = new ThirdPartySkuChannelSnapshotDTO();
        channel.setChannelType("1101");
        channel.setSupplyPrice(supplyPrice);
        channel.setMarketPrice(Money.of(109900));
        channel.setSalesStatus(PalletGoodsEnum.OutState.ON_SHELF);
        sku.setChannels(List.of(channel));
        snapshot.setSkuList(List.of(sku));
        return snapshot;
    }
}
