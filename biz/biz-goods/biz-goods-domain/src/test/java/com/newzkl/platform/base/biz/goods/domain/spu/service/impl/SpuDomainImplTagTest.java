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
import com.newzkl.platform.base.biz.goods.domain.spu.tag.GoodsTagResolver;
import com.newzkl.platform.base.biz.goods.domain.spu.tag.rule.DeliverWithin48hTagRule;
import com.newzkl.platform.base.biz.goods.domain.spu.tag.rule.ShortVideoTagRule;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsTagEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 商品域标签回填测试
 *
 * <p>本期只判断「48小时发货」: 列表与详情按发货时效回填 {@code tagList}, 其它时效返回空列表</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("商品域标签回填")
class SpuDomainImplTagTest {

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
                new GoodsTagResolver(List.of(new DeliverWithin48hTagRule(), new ShortVideoTagRule())));
        when(materialVideoApi.spuIdsWithVideos(any())).thenReturn(List.of());
    }

    @Test
    @DisplayName("列表: 按发货时效回填标签")
    void querySpuPage_shouldFillTagsByDeliverTimeType() {
        when(spuRepository.querySpuPage(any())).thenReturn(page(
                spuDto(1L, SpuEnum.DeliverTimeType.DAY_LESS_2),
                spuDto(2L, SpuEnum.DeliverTimeType.DAY_LESS_3)));
        when(spuRepository.skuVOList(any())).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);

            Page<SpuVO> result = spuDomain.querySpuPage(new SpuQuery());

            SpuVO hit = record(result, 1L);
            assertEquals(1, hit.getTagList().size());
            assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(), hit.getTagList().get(0).getCode());
            assertEquals("48小时发货", hit.getTagList().get(0).getName());

            SpuVO miss = record(result, 2L);
            assertTrue(miss.getTagList().isEmpty());
        }
    }

    @Test
    @DisplayName("列表: 有短视频时输出短视频标签")
    void querySpuPage_shouldFillShortVideoTag() {
        when(spuRepository.querySpuPage(any())).thenReturn(page(
                spuDto(1L, SpuEnum.DeliverTimeType.DAY_LESS_3)));
        when(spuRepository.skuVOList(any())).thenReturn(List.of());
        when(materialVideoApi.spuIdsWithVideos(any())).thenReturn(List.of(1L));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);

            SpuVO result = record(spuDomain.querySpuPage(new SpuQuery()), 1L);

            assertEquals(1, result.getTagList().size());
            assertEquals(GoodsTagEnum.SHORT_VIDEO.getCode(), result.getTagList().get(0).getCode());
            assertEquals("短视频", result.getTagList().get(0).getName());
        }
    }

    @Test
    @DisplayName("详情: 有短视频时输出短视频标签")
    void voByQuery_shouldFillShortVideoTag() {
        when(spuRepository.detail(any(SpuQuery.class)))
                .thenReturn(spuDto(1L, SpuEnum.DeliverTimeType.DAY_LESS_3));
        when(materialVideoApi.spuIdsWithVideos(List.of(1L))).thenReturn(List.of(1L));

        SpuVO result = spuDomain.voByQuery(new SpuQuery());

        assertEquals(1, result.getUploadVideoFlag());
        assertEquals(1, result.getTagList().size());
        assertEquals(GoodsTagEnum.SHORT_VIDEO.getCode(), result.getTagList().get(0).getCode());
    }

    @Test
    @DisplayName("详情: 按发货时效回填标签")
    void voByQuery_shouldFillTagsByDeliverTimeType() {
        when(spuRepository.detail(any(SpuQuery.class)))
                .thenReturn(spuDto(1L, SpuEnum.DeliverTimeType.DAY_LESS_2));

        SpuVO result = spuDomain.voByQuery(new SpuQuery());

        assertEquals(1, result.getTagList().size());
        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(), result.getTagList().get(0).getCode());
    }

    @Test
    @DisplayName("详情: 记录不存在时返回 null 不报错")
    void voByQuery_shouldKeepNullWhenAbsent() {
        when(spuRepository.detail(any(SpuQuery.class))).thenReturn(null);

        assertNull(spuDomain.voByQuery(new SpuQuery()));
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

    private static SpuDTO spuDto(Long id, SpuEnum.DeliverTimeType deliverTimeType) {
        SpuDTO spu = new SpuDTO();
        spu.setId(id);
        spu.setName("goods-" + id);
        spu.setDeliverTimeType(deliverTimeType);
        return spu;
    }
}
