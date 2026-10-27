package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 门店总销量回写领域行为测试
 *
 * <p>背景: BI 汇总门店已支付售出件数后需要回写门店历史累计总销量,
 * 领域层只负责把回写请求转交仓储, 单调(只升不降)语义由仓储落库实现。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店总销量回写-领域委托")
class StoreDomainImplTotalSellNumTest {

    /** 门店ID */
    private static final Long STORE_ID = 9L;

    /** 汇总总销量 */
    private static final Long TOTAL_SELL_NUM = 12L;

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private UserFollowApi userFollowApi;

    @Mock
    private DistributionApi distributionApi;

    @InjectMocks
    private StoreDomainImpl storeDomain;

    @Test
    @DisplayName("回写总销量: 委托仓储单调更新")
    void shouldDelegateTotalSellNumToRepository() {
        storeDomain.updateTotalSellNum(STORE_ID, TOTAL_SELL_NUM);

        verify(storeRepository).updateTotalSellNum(STORE_ID, TOTAL_SELL_NUM);
    }

    @Test
    @DisplayName("回写总销量: 门店ID或总销量为空时忽略")
    void shouldIgnoreNullTotalSellNum() {
        storeDomain.updateTotalSellNum(null, TOTAL_SELL_NUM);
        storeDomain.updateTotalSellNum(STORE_ID, null);
        storeDomain.updateTotalSellNum(null, null);

        verify(storeRepository, never()).updateTotalSellNum(any(), any());
    }
}
