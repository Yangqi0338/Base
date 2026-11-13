package com.newzkl.platform.base.biz.market.domain.relation.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsTagEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.vo.GoodsTagVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 选品中心列表标签回填测试
 *
 * <p>平台列表经批量商品查询回填标签; 渠道商列表经 {@code ApiSpuVO} 同名拷贝透传标签</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("选品中心列表标签回填")
class GoodsRelationDomainImplTagTest {

    private static final Long CHANNEL_ID = 90001L;

    @Mock
    private GoodsRelationRepository goodsRelationRepository;
    @Mock
    private MarketDomain marketDomain;
    @Mock
    private StoreGoodsApi storeGoodsApi;
    @Mock
    private FinanceApi financeApi;
    @Mock
    private GoodsApi goodsApi;

    private GoodsRelationDomainImpl goodsRelationDomain;

    @BeforeEach
    void setUp() {
        goodsRelationDomain = new GoodsRelationDomainImpl(goodsRelationRepository, marketDomain,
                storeGoodsApi, financeApi, goodsApi);
    }

    @Test
    @DisplayName("平台列表: 按商品批量回填标签")
    void platformQueryMarketGoodsList_shouldFillTags() {
        GoodsListQuery req = new GoodsListQuery();
        GoodsRelationListVO hit = new GoodsRelationListVO();
        hit.setGoodsId(1L);
        GoodsRelationListVO miss = new GoodsRelationListVO();
        miss.setGoodsId(2L);
        Page<GoodsRelationListVO> page = new Page<>(1, 10);
        page.setRecords(List.of(hit, miss));
        when(goodsRelationRepository.queryGoodsRelationList(req)).thenReturn(page);
        when(goodsApi.spuListByIds(List.of(1L, 2L)))
                .thenReturn(List.of(spu(1L, true, false), spu(2L, false, false)));

        Page<GoodsRelationListVO> result = goodsRelationDomain.platformQueryMarketGoodsList(req);

        assertEquals(1, result.getRecords().get(0).getTagList().size());
        assertEquals("48小时发货", result.getRecords().get(0).getTagList().get(0).getName());
        assertTrue(result.getRecords().get(1).getTagList().isEmpty());
    }

    @Test
    @DisplayName("渠道商列表: 标签随 ApiSpuVO 透传")
    void channelQuerySelectGoodsList_shouldCarryTags() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM);
        Page<ApiSpuVO> spuPage = new Page<>(1, 10);
        spuPage.setRecords(List.of(spu(1L, true, true)));
        spuPage.setTotal(1);
        when(goodsApi.spuSalePage(any())).thenReturn(spuPage);
        when(storeGoodsApi.queryChannelExistGoodsIds(eq(CHANNEL_ID), anyList())).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            Page<GoodsRelationListVO> result =
                    goodsRelationDomain.channelQuerySelectGoodsList(new MarketGoodsQuery());

            assertEquals(2, result.getRecords().get(0).getTagList().size());
            assertEquals(GoodsTagEnum.SHORT_VIDEO.getCode(),
                    result.getRecords().get(0).getTagList().get(0).getCode());
            assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(),
                    result.getRecords().get(0).getTagList().get(1).getCode());
        }
    }

    private static ApiSpuVO spu(Long id, boolean deliverWithin48h, boolean hasVideo) {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(id);
        spu.setName("goods-" + id);
        spu.setImg("img-" + id);
        spu.setState(SpuEnum.State.SALE);
        spu.setDeliverTimeType(deliverWithin48h
                ? SpuEnum.DeliverTimeType.DAY_LESS_2
                : SpuEnum.DeliverTimeType.DAY_LESS_3);
        List<GoodsTagVO> tags = new ArrayList<>();
        if (hasVideo) {
            tags.add(GoodsTagEnum.SHORT_VIDEO.toVO());
        }
        if (deliverWithin48h) {
            tags.add(GoodsTagEnum.DELIVER_WITHIN_48H.toVO());
        }
        spu.setTagList(tags);
        return spu;
    }
}
