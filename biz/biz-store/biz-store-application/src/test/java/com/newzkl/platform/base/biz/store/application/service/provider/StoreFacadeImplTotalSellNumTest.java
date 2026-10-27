package com.newzkl.platform.base.biz.store.application.service.provider;

import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.facade.model.StoreTotalSellNumRpcReq;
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
 * 门店总销量回写 Facade 测试
 *
 * <p>背景: BI 汇总门店累计销量后通过门店 Facade 回写, Facade 仅做入参校验并转交领域服务。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店总销量回写-Facade委托")
class StoreFacadeImplTotalSellNumTest {

    /** 门店ID */
    private static final Long STORE_ID = 9L;

    /** 汇总总销量 */
    private static final Long TOTAL_SELL_NUM = 12L;

    @Mock
    private StoreDomain storeDomain;

    @InjectMocks
    private StoreFacadeImpl storeFacade;

    @Test
    @DisplayName("回写总销量: 转交领域服务")
    void shouldDelegateToStoreDomain() {
        storeFacade.updateTotalSellNum(StoreTotalSellNumRpcReq.of(STORE_ID, TOTAL_SELL_NUM));

        verify(storeDomain).updateTotalSellNum(STORE_ID, TOTAL_SELL_NUM);
    }

    @Test
    @DisplayName("回写总销量: 请求或门店ID或总销量为空时忽略")
    void shouldIgnoreNullTotalSellNum() {
        storeFacade.updateTotalSellNum(StoreTotalSellNumRpcReq.of(STORE_ID, null));
        storeFacade.updateTotalSellNum(StoreTotalSellNumRpcReq.of(null, TOTAL_SELL_NUM));
        storeFacade.updateTotalSellNum(null);

        verify(storeDomain, never()).updateTotalSellNum(any(), any());
    }
}
