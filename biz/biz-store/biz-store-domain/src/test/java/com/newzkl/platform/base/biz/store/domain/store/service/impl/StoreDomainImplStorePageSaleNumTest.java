package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreMessageApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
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
 * 门店列表累计销量返回测试
 *
 * <p>背景: 门店销量口径改为 BI 回写的历史累计真实销量, 门店列表每条记录沿用
 * {@code storeSaleNum} 字段返回各自的累计值, 尚无销量时返回 0。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店列表-累计销量返回")
class StoreDomainImplStorePageSaleNumTest {

    /** 有累计销量的门店ID */
    private static final Long SOLD_STORE_ID = 1L;

    /** 尚无销量的门店ID */
    private static final Long NEW_STORE_ID = 2L;

    /** 持久化的累计总销量 */
    private static final Long TOTAL_SELL_NUM = 6L;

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
    @DisplayName("门店列表: 逐条返回持久化累计总销量")
    void shouldReturnTotalSellNumForEachStore() {
        Page<StoreDTO> sourcePage = new Page<>(1, 10);
        sourcePage.setRecords(List.of(storeDTO(SOLD_STORE_ID, 100L, TOTAL_SELL_NUM),
                storeDTO(NEW_STORE_ID, 200L, null)));
        when(storeRepository.storePage(any(StoreQuery.class))).thenReturn(sourcePage);
        when(userFollowApi.countFollower(any())).thenReturn(0);

        Page<StoreRes> result = storeDomain.storePage(new StoreQuery());

        List<StoreRes> records = result.getRecords();
        assertEquals(2, records.size());
        assertEquals(SOLD_STORE_ID, records.get(0).getId());
        assertEquals(TOTAL_SELL_NUM, records.get(0).getStoreSaleNum().longValue());
        assertEquals(NEW_STORE_ID, records.get(1).getId());
        assertEquals(0L, records.get(1).getStoreSaleNum().longValue());
    }

    private StoreDTO storeDTO(Long storeId, Long channelId, Long totalSellNum) {
        StoreDTO storeDTO = new StoreDTO();
        storeDTO.setId(storeId);
        storeDTO.setName("门店-" + storeId);
        storeDTO.setChannelId(channelId);
        storeDTO.setTotalSellNum(totalSellNum);
        return storeDTO;
    }
}
