package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreEventApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreMessageApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 门店累计支付统计领域测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店累计支付统计累加")
class StoreDomainImplIncreasePayStatsTest {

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
    @DisplayName("按门店调用仓储累加支付统计")
    void increasePayStats_shouldDelegateToRepository() {
        storeDomain.increasePayStats(7L, Money.of("88.50"));

        verify(storeRepository).increasePayStats(7L, Money.of("88.50"));
    }

    @Test
    @DisplayName("门店为空时不调用仓储")
    void increasePayStats_shouldSkipNullStore() {
        storeDomain.increasePayStats(null, Money.of("88.50"));

        verify(storeRepository, never()).increasePayStats(any(), any());
    }
}
