package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsRecordProcessor;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuChannelSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuSaleAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 第三方商品数据同步测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("第三方商品数据同步")
class SpuDomainImplThirdPartySyncTest {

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

    private SpuDomainImpl spuDomain;

    @BeforeEach
    void setUp() {
        spuDomain = new SpuDomainImpl(spuRepository, spuCategoryRepository, brandRepository,
                eventApi, distributionApi, accountBriefApi, materialVideoApi, dictApi, goodsProcessor);
    }

    @Test
    @DisplayName("覆盖会订货字段并保留平台字段")
    void syncsThirdPartyFieldsAndKeepsPlatformFields() {
        when(spuRepository.spuId(SpuEnum.ChannelType.OUT, "hdh-1", PlatformTypeEnum.HUI_DING_HUO)).thenReturn(10L);
        when(spuRepository.detail(10L)).thenReturn(currentSpu());
        when(spuRepository.skuVOList(any())).thenReturn(List.of(currentSku()));

        spuDomain.syncThirdPartyGoods(snapshot());

        ArgumentCaptor<SpuDTO> captor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuRepository, org.mockito.Mockito.atLeastOnce()).spuUpdate(captor.capture());
        SpuDTO saved = captor.getAllValues().stream()
                .filter(it -> it.getSkuList() != null)
                .reduce((left, right) -> right)
                .orElseThrow();
        assertEquals(SpuEnum.State.PLATFORM_DOWN, saved.getState());
        assertEquals(PalletGoodsEnum.OutState.ON_SHELF, saved.getOutState());
        assertEquals("新名称", saved.getName());
        assertEquals("新标题", saved.getTitle());
        assertEquals(1L, saved.getCategoryId());
        assertEquals(2L, saved.getBrandId());
        assertEquals("平台分类", saved.getExpand().getCategoryName());
        assertEquals("平台品牌", saved.getExpand().getBrandName());
        assertEquals(1, saved.getSkuList().size());
        SkuDTO sku = saved.getSkuList().get(0);
        assertEquals(100L, sku.getId());
        assertEquals(5000, sku.getSalePrice().getCent());
        assertEquals(8000, sku.getUnitPrice().getCent());
        assertEquals(3300, sku.getSupplyPrice().getCent());
        assertEquals(109900, sku.getMarketPrice().getCent());
        assertEquals("CODE-1", sku.getItemCode());
        assertEquals(PalletGoodsEnum.OutState.ON_SHELF, sku.getExpand().getSalesStatus());
        verify(distributionApi).refreshSnapshot(10L);
    }

    @Test
    @DisplayName("快照缺失的本地 SKU 置不可售且不删除")
    void marksMissingSkuUnavailable() {
        when(spuRepository.spuId(SpuEnum.ChannelType.OUT, "hdh-1", PlatformTypeEnum.HUI_DING_HUO)).thenReturn(10L);
        when(spuRepository.detail(10L)).thenReturn(currentSpu());
        when(spuRepository.skuVOList(any())).thenReturn(List.of(currentSku()));

        ThirdPartyGoodsSnapshotDTO snapshot = snapshot();
        snapshot.getSkuList().get(0).setOutSkuId("sku-2");
        spuDomain.syncThirdPartyGoods(snapshot);

        ArgumentCaptor<SpuDTO> captor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuRepository, org.mockito.Mockito.atLeastOnce()).spuUpdate(captor.capture());
        SpuDTO saved = captor.getAllValues().stream()
                .filter(it -> it.getSkuList() != null)
                .reduce((left, right) -> right)
                .orElseThrow();
        SkuDTO retained = saved.getSkuList().stream()
                .filter(sku -> "sku-1".equals(sku.getOutSkuId()))
                .findFirst()
                .orElseThrow();
        assertEquals(100L, retained.getId());
        assertEquals(PalletGoodsEnum.OutState.OFF_SHELF, retained.getExpand().getSalesStatus());
        assertEquals(5000, retained.getSalePrice().getCent());
    }

    @Test
    @DisplayName("空 SKU 快照不同步")
    void emptySnapshotDoesNothing() {
        ThirdPartyGoodsSnapshotDTO snapshot = snapshot();
        snapshot.setSkuList(null);
        spuDomain.syncThirdPartyGoods(snapshot);

        verify(spuRepository, never()).spuId(any(), any(), any());
        verify(spuRepository, never()).spuUpdate(any());
    }

    private SpuDTO currentSpu() {
        SpuDTO spu = new SpuDTO();
        spu.setId(10L);
        spu.setChannelType(SpuEnum.ChannelType.OUT);
        spu.setOutSpuId("hdh-1");
        spu.setPlatformType(PlatformTypeEnum.HUI_DING_HUO);
        spu.setState(SpuEnum.State.PLATFORM_DOWN);
        spu.setName("旧名称");
        spu.setCategoryId(1L);
        spu.setBrandId(2L);
        spu.setSalePrice(Money.of(5000));
        spu.setUnitPrice(Money.of(8000));
        SpuExpandVO expand = new SpuExpandVO();
        expand.setCategoryName("平台分类");
        expand.setBrandName("平台品牌");
        spu.setExpand(expand);
        spu.setSpuSaleAttributeList(List.of());
        spu.setSpuParamAttributeList(List.of());
        return spu;
    }

    private SkuDTO currentSku() {
        SkuDTO sku = new SkuDTO();
        sku.setId(100L);
        sku.setSpuId(10L);
        sku.setOutSkuId("sku-1");
        sku.setName("旧SKU");
        sku.setSupplyPrice(Money.of(3000));
        sku.setMarketPrice(Money.of(4000));
        sku.setSalePrice(Money.of(5000));
        sku.setUnitPrice(Money.of(8000));
        SkuExpandVO expand = new SkuExpandVO();
        expand.setChannelType("1101");
        sku.setExpand(expand);
        return sku;
    }

    private ThirdPartyGoodsSnapshotDTO snapshot() {
        ThirdPartyGoodsSnapshotDTO snapshot = new ThirdPartyGoodsSnapshotDTO();
        snapshot.setOutSpuId("hdh-1");
        snapshot.setPlatformType(PlatformTypeEnum.HUI_DING_HUO);
        snapshot.setOutState(PalletGoodsEnum.OutState.ON_SHELF);
        snapshot.setName("新名称");
        snapshot.setOriginalName("新标题");
        snapshot.setImageList(List.of("https://img.example.com/1.jpg"));
        snapshot.setRichDesc("<p>详情</p>");
        snapshot.setSellingPoints(List.of("卖点"));
        ThirdPartySkuSnapshotDTO sku = new ThirdPartySkuSnapshotDTO();
        sku.setOutSkuId("sku-1");
        sku.setImg("https://img.example.com/sku.jpg");
        SkuSaleAttributeVO attribute = new SkuSaleAttributeVO();
        attribute.setName("颜色");
        attribute.setValue("白");
        sku.setSaleAttributes(List.of(attribute));
        sku.setUnit("1件");
        ThirdPartySkuChannelSnapshotDTO channel = new ThirdPartySkuChannelSnapshotDTO();
        channel.setChannelType("1101");
        channel.setSupplyPrice(Money.of(3300));
        channel.setMarketPrice(Money.of(109900));
        channel.setSalesStatus(PalletGoodsEnum.OutState.ON_SHELF);
        channel.setItemCode("CODE-1");
        channel.setMinBuyNum(2);
        sku.setChannels(List.of(channel));
        snapshot.setSkuList(List.of(sku));
        return snapshot;
    }
}
