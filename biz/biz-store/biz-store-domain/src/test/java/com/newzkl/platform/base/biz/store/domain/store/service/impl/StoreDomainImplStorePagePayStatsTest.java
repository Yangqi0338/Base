package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreMessageApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 门店列表累计支付统计字段映射测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店列表-累计支付统计返回")
class StoreDomainImplStorePagePayStatsTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private UserFollowApi userFollowApi;
    @Mock
    private StoreMessageApi storeMessageApi;
    @Mock
    private StoreCategoryRepository storeCategoryRepository;

    @InjectMocks
    private StoreDomainImpl storeDomain;

    @Test
    @DisplayName("逐条返回累计支付订单数与营业额, 缺省返回零值")
    void storePage_shouldMapPayStatsWithZeroDefaults() {
        StoreDTO withStats = new StoreDTO();
        withStats.setId(1L);
        withStats.setChannelId(100L);
        withStats.setTotalPayOrderCount(3L);
        withStats.setTotalPayAmount(Money.of("12.34"));
        StoreDTO withoutStats = new StoreDTO();
        withoutStats.setId(2L);
        withoutStats.setChannelId(200L);
        Page<StoreDTO> source = new Page<>(1, 10);
        source.setRecords(List.of(withStats, withoutStats));
        when(storeRepository.storePage(any(StoreQuery.class))).thenReturn(source);
        when(userFollowApi.countFollower(any())).thenReturn(0);

        Page<StoreRes> result = storeDomain.storePage(new StoreQuery());

        StoreRes first = result.getRecords().get(0);
        assertEquals(3L, first.getPayOrderCount());
        assertEquals(Money.of("12.34"), first.getTotalPayAmount());
        StoreRes second = result.getRecords().get(1);
        assertEquals(0L, second.getPayOrderCount());
        assertEquals(Money.ZERO, second.getTotalPayAmount());
    }
}
