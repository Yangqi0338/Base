package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SpuDomainImpl} 商品分页总库存回填测试
 *
 * <p>覆盖页内批量回填 skuList、总库存按 SKU 求和、空库存按 0、空页不查 SKU</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("商品分页总库存回填")
class SpuDomainImplQuerySpuPageTest {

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
                eventApi, distributionApi, accountBriefApi, materialVideoApi, dictApi, null,
                SpuDomainImplTestSupport.spuAssembler());
        when(materialVideoApi.spuIdsWithVideos(any())).thenReturn(List.of());
    }

    @Test
    @DisplayName("页内回填 skuList 并按 SKU 库存求和")
    void shouldFillSkuListAndSumStock() {
        when(spuRepository.querySpuPage(any())).thenReturn(page(spuDto(1L), spuDto(2L)));
        when(spuRepository.skuVOList(any())).thenReturn(List.of(
                skuDto(1L, 5), skuDto(1L, 7), skuDto(2L, null), skuDto(2L, 3)));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);

            Page<SpuVO> result = spuDomain.querySpuPage(new SpuQuery());

            SpuVO spu1 = record(result, 1L);
            SpuVO spu2 = record(result, 2L);
            assertEquals(12, spu1.getStock().intValue(), "SPU1 总库存为 SKU 之和");
            assertNotNull(spu1.getSkuList());
            assertEquals(2, spu1.getSkuList().size());
            assertEquals(3, spu2.getStock().intValue(), "SPU2 空库存按 0 计");
        }

        ArgumentCaptor<SkuQuery> captor = ArgumentCaptor.forClass(SkuQuery.class);
        verify(spuRepository).skuVOList(captor.capture());
        assertTrue(captor.getValue().getSpuIdList().containsAll(List.of(1L, 2L)), "按当前页 SPU 批量查 SKU");
    }

    @Test
    @DisplayName("页内批量回填素材视频数量与上传标记")
    void shouldFillVideoCounts() {
        when(spuRepository.querySpuPage(any())).thenReturn(page(spuDto(1L), spuDto(2L), spuDto(3L)));
        when(spuRepository.skuVOList(any())).thenReturn(List.of());
        when(materialVideoApi.spuVideoCounts(List.of(1L, 2L, 3L)))
                .thenReturn(Map.of(1L, 2, 2L, 1));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);

            Page<SpuVO> result = spuDomain.querySpuPage(new SpuQuery());

            assertEquals(2, record(result, 1L).getVideoCount());
            assertEquals(1, record(result, 2L).getVideoCount());
            assertEquals(0, record(result, 3L).getVideoCount());
            assertEquals(1, record(result, 1L).getUploadVideoFlag());
            assertEquals(1, record(result, 2L).getUploadVideoFlag());
            assertEquals(0, record(result, 3L).getUploadVideoFlag());
        }
    }

    @Test
    @DisplayName("无 SKU 的 SPU 总库存为 0 且 skuList 为空列表")
    void shouldReturnZeroStockWhenNoSku() {
        when(spuRepository.querySpuPage(any())).thenReturn(page(spuDto(1L)));
        when(spuRepository.skuVOList(any())).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);

            Page<SpuVO> result = spuDomain.querySpuPage(new SpuQuery());

            SpuVO spu1 = record(result, 1L);
            assertEquals(0, spu1.getStock().intValue());
            assertNotNull(spu1.getSkuList());
            assertTrue(spu1.getSkuList().isEmpty());
        }
    }

    @Test
    @DisplayName("空页不查 SKU")
    void shouldNotQuerySkuWhenPageEmpty() {
        when(spuRepository.querySpuPage(any())).thenReturn(page());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);

            Page<SpuVO> result = spuDomain.querySpuPage(new SpuQuery());

            assertTrue(result.getRecords().isEmpty());
        }
        verify(spuRepository, never()).skuVOList(any());
        verify(materialVideoApi, never()).spuVideoCounts(any());
    }

    private static SpuVO record(Page<SpuVO> page, Long id) {
        return page.getRecords().stream()
                .filter(vo -> id.equals(vo.getId()))
                .findFirst()
                .orElseThrow();
    }

    private static Page<SpuDTO> page(SpuDTO... records) {
        Page<SpuDTO> page = new Page<>(1, 10);
        page.setRecords(List.of(records));
        page.setTotal(records.length);
        return page;
    }

    private static SpuDTO spuDto(Long id) {
        SpuDTO spu = new SpuDTO();
        spu.setId(id);
        spu.setName("goods-" + id);
        return spu;
    }

    private static SkuDTO skuDto(Long spuId, Integer stock) {
        SkuDTO sku = new SkuDTO();
        sku.setSpuId(spuId);
        sku.setStock(stock);
        return sku;
    }
}