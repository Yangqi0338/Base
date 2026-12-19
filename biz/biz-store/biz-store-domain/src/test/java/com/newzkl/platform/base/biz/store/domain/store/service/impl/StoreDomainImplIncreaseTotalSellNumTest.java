package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreEventApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreMessageApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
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
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * 门店累计总销量累加测试
 *
 * <p>支付成功事件按门店汇总商品数量, 原子累加 store.total_sell_num</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店累计总销量累加")
class StoreDomainImplIncreaseTotalSellNumTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private UserFollowApi userFollowApi;
    @Mock
    private StoreMessageApi storeMessageApi;
    @Mock
    private StoreCategoryRepository storeCategoryRepository;
    @Mock
    private StoreEventApi storeEventApi;

    private StoreDomainImpl storeDomain;

    @BeforeEach
    void setUp() {
        storeDomain = new StoreDomainImpl(storeRepository, userFollowApi, storeMessageApi,
                storeCategoryRepository, storeEventApi);
    }

    @Test
    @DisplayName("按门店汇总商品数量并跳过无效行")
    void increaseTotalSellNum_shouldAggregateByStore() {
        List<SkuOrderMessageVO> items = new ArrayList<>();
        items.add(item(7L, 2));
        items.add(item(7L, 1));
        items.add(item(8L, 4));
        items.add(item(null, 9));
        items.add(item(7L, 0));
        items.add(item(7L, null));

        storeDomain.increaseTotalSellNum(items);

        verify(storeRepository).increaseTotalSellNum(7L, 3L);
        verify(storeRepository).increaseTotalSellNum(8L, 4L);
        verify(storeRepository, times(2)).increaseTotalSellNum(any(), any());
        verify(storeRepository, never()).increaseTotalSellNum(isNull(), any());
        verify(storeRepository, never()).increaseTotalSellNum(any(), isNull());
    }

    @Test
    @DisplayName("空商品行不调用仓库")
    void increaseTotalSellNum_shouldDoNothingWhenItemsEmpty() {
        storeDomain.increaseTotalSellNum(new ArrayList<>());

        verify(storeRepository, never()).increaseTotalSellNum(any(), any());
    }

    private SkuOrderMessageVO item(Long storeId, Integer count) {
        SkuOrderMessageVO item = new SkuOrderMessageVO();
        item.setStoreId(storeId);
        item.setCount(count);
        return item;
    }
}
