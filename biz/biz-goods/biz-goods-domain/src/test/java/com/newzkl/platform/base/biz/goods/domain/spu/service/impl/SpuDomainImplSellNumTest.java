package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.tag.GoodsTagResolver;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 商品销量累加测试
 *
 * <p>支付成功事件按 SPU 聚合商品数量, 只对有效行调用仓库递增</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("商品销量累加")
class SpuDomainImplSellNumTest {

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
        spuDomain = new SpuDomainImpl(spuRepository, spuCategoryRepository, brandRepository, eventApi,
                distributionApi, accountBriefApi, materialVideoApi, dictApi, null,
                new GoodsTagResolver(List.of()));
    }

    @Test
    @DisplayName("按 SPU 聚合商品数量并跳过无效行")
    void increaseSellNum_shouldAggregateBySpu() {
        List<SkuOrderMessageVO> items = new ArrayList<>();
        items.add(item(1L, 2));
        items.add(item(1L, 1));
        items.add(item(2L, 0));
        items.add(item(null, 9));

        spuDomain.increaseSellNum(items);

        verify(spuRepository).increaseSellNum(1L, 3);
        verify(spuRepository, never()).increaseSellNum(eq(2L), anyInt());
        verify(spuRepository, never()).increaseSellNum(isNull(), anyInt());
    }

    @Test
    @DisplayName("空商品行不调用仓库")
    void increaseSellNum_shouldDoNothingWhenItemsEmpty() {
        spuDomain.increaseSellNum(new ArrayList<>());

        verify(spuRepository, never()).increaseSellNum(any(), anyInt());
    }

    private SkuOrderMessageVO item(Long spuId, Integer count) {
        SkuOrderMessageVO item = new SkuOrderMessageVO();
        item.setSpuId(spuId);
        item.setCount(count);
        return item;
    }
}
