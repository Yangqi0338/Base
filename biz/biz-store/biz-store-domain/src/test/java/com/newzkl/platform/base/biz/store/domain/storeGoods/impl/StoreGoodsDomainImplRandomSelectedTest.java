package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.vo.DistributionRandomVO;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 铺货随机列表分类子树过滤测试
 *
 * <p>覆盖: ①任意层级分类入参先展开为自身与全部下级再查询;
 * ②分类无匹配下级时直接返回空页; ③未传分类时不触发展开查询</p>
 *
 * @author KC
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("铺货随机列表分类子树过滤")
class StoreGoodsDomainImplRandomSelectedTest {

    /**
     * 一级分类主键
     */
    private static final Long ROOT_CATEGORY_ID = 1L;

    /**
     * 不存在的分类主键
     */
    private static final Long MISSING_CATEGORY_ID = 99L;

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
    }

    @Test
    @DisplayName("一级分类展开为自身与全部下级分类后按集合查询")
    void randomSelectedGoodsPageExpandsCategorySubtree() {
        DistributionRandomPageQuery query = query(ROOT_CATEGORY_ID);
        when(goodsApi.categoryIdListWithDescendants(ROOT_CATEGORY_ID)).thenReturn(List.of(1L, 2L, 3L));
        when(storeGoodsRepository.randomSelectedGoodsPage(any())).thenReturn(new Page<StoreGoodsDTO>(1, 10));

        storeGoodsDomain.randomSelectedGoodsPage(query);

        ArgumentCaptor<DistributionRandomPageQuery> captor =
                ArgumentCaptor.forClass(DistributionRandomPageQuery.class);
        verify(storeGoodsRepository).randomSelectedGoodsPage(captor.capture());
        assertEquals(List.of(1L, 2L, 3L), captor.getValue().getCategoryIdList());
    }

    @Test
    @DisplayName("分类无匹配下级时直接返回空页")
    void randomSelectedGoodsPageReturnsEmptyPageWhenCategoryMissing() {
        DistributionRandomPageQuery query = query(MISSING_CATEGORY_ID);
        when(goodsApi.categoryIdListWithDescendants(MISSING_CATEGORY_ID)).thenReturn(List.of());

        Page<DistributionRandomVO> page = storeGoodsDomain.randomSelectedGoodsPage(query);

        assertTrue(page.getRecords().isEmpty());
        assertEquals(0L, page.getTotal());
        verify(storeGoodsRepository, never()).randomSelectedGoodsPage(any());
    }

    @Test
    @DisplayName("未传分类时不触发展开查询")
    void randomSelectedGoodsPageSkipsSubtreeLookupWithoutCategory() {
        DistributionRandomPageQuery query = query(null);
        when(storeGoodsRepository.randomSelectedGoodsPage(any())).thenReturn(new Page<StoreGoodsDTO>(1, 10));

        storeGoodsDomain.randomSelectedGoodsPage(query);

        verify(goodsApi, never()).categoryIdListWithDescendants(any());
        assertNull(query.getCategoryIdList());
    }

    @Test
    @DisplayName("后台铺货列表同样按分类子树过滤")
    void queryDistributionsExpandsCategorySubtree() {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setCategoryId(ROOT_CATEGORY_ID);
        query.setPageNo(1);
        query.setPageSize(10);
        when(goodsApi.categoryIdListWithDescendants(ROOT_CATEGORY_ID)).thenReturn(List.of(1L, 2L, 3L));
        when(storeGoodsRepository.page(any())).thenReturn(new Page<StoreGoodsDTO>(1, 10));
        when(goodsApi.spuList(anyList())).thenReturn(List.of());

        storeGoodsDomain.queryDistributions(query);

        ArgumentCaptor<StoreGoodsQuery> captor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).page(captor.capture());
        assertEquals(List.of(1L, 2L, 3L), captor.getValue().getSpuCategoryIdList());
        assertNull(captor.getValue().getCategoryId());
    }

    private DistributionRandomPageQuery query(Long categoryId) {
        DistributionRandomPageQuery query = new DistributionRandomPageQuery();
        query.setCategoryId(categoryId);
        query.setPageNo(1);
        query.setPageSize(10);
        return query;
    }
}
