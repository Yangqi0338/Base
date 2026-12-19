package com.newzkl.platform.base.biz.store.application.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatBalanceInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

/**
 * 门店详情累计支付统计字段映射测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店详情-累计支付统计返回")
class StoreServiceImplPayStatsTest {

    @Mock
    private StoreDomain storeDomain;
    @Mock
    private StoreAccountDomain storeAccountDomain;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private UserFollowApi userFollowApi;
    @Mock
    private PayApi payApi;
    @Mock
    private GoodsSeatApi goodsSeatApi;
    @Mock
    private AccountApi accountApi;
    @Mock
    private PurseApi purseApi;
    @Mock
    private StoreGoodsRepository storeGoodsRepository;
    @Mock
    private StoreCategoryRepository storeCategoryRepository;

    @InjectMocks
    private StoreServiceImpl storeService;

    @Test
    @DisplayName("详情返回累计支付订单数与营业额")
    void store_shouldMapPayStats() {
        StoreDTO dto = new StoreDTO();
        dto.setId(9L);
        dto.setChannelId(100L);
        dto.setTotalPayOrderCount(4L);
        dto.setTotalPayAmount(Money.of("99.90"));
        when(storeDomain.store(9L)).thenReturn(dto);
        stubSidePorts();

        StoreRes result = storeService.store(9L);

        assertNotNull(result);
        assertEquals(4L, result.getPayOrderCount());
        assertEquals(Money.of("99.90"), result.getTotalPayAmount());
    }

    @Test
    @DisplayName("详情无累计数据时返回零值")
    void store_shouldReturnZeroWhenPayStatsAbsent() {
        StoreDTO dto = new StoreDTO();
        dto.setId(9L);
        dto.setChannelId(100L);
        when(storeDomain.store(9L)).thenReturn(dto);
        stubSidePorts();

        StoreRes result = storeService.store(9L);

        assertNotNull(result);
        assertEquals(0L, result.getPayOrderCount());
        assertEquals(Money.ZERO, result.getTotalPayAmount());
    }

    private void stubSidePorts() {
        when(userFollowApi.countFollower(any())).thenReturn(0);
        when(storeAccountDomain.storeAccountCount(anyList())).thenReturn(Map.of(9L, 1));
        GoodsSeatBalanceInfo seatInfo = new GoodsSeatBalanceInfo();
        seatInfo.setTotal(1);
        seatInfo.setLeft(1);
        when(goodsSeatApi.queryChannelGoodsSeat(any())).thenReturn(seatInfo);
        when(accountApi.queryAccountsByIds(anyList())).thenReturn(Map.of());
        when(purseApi.queryChannelPurchaseBalance(any())).thenReturn(Money.ZERO);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of());
    }
}
