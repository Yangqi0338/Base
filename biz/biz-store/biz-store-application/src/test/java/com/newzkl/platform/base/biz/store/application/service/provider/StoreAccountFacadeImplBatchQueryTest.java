package com.newzkl.platform.base.biz.store.application.service.provider;

import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountRelationRpcVO;
import com.newzkl.platform.base.biz.store.model.res.StoreAccountRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 门店客户关系 Facade 批量查询测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店客户关系 Facade 批量查询")
class StoreAccountFacadeImplBatchQueryTest {

    @Mock
    private StoreAccountDomain storeAccountDomain;

    @Test
    @DisplayName("按账号批量映射关联门店 RPC 出参")
    void batchQueryByAccountIds_mapsDomainResult() {
        StoreAccountRes storeAccountRes = new StoreAccountRes();
        storeAccountRes.setAccountId(100L);
        storeAccountRes.setStoreId(200L);
        storeAccountRes.setStoreName("一号门店");
        when(storeAccountDomain.batchQueryStoreByAccountIds(List.of(100L)))
                .thenReturn(Map.of(100L, storeAccountRes));
        StoreAccountFacadeImpl facade = new StoreAccountFacadeImpl();
        ReflectionTestUtils.setField(facade, "storeAccountDomain", storeAccountDomain);

        List<StoreAccountRelationRpcVO> result = facade.batchQueryByAccountIds(
                StoreAccountBatchRpcQuery.of(List.of(100L)));

        assertEquals(1, result.size());
        assertEquals(100L, result.getFirst().getAccountId());
        assertEquals(200L, result.getFirst().getStoreId());
        assertEquals("一号门店", result.getFirst().getStoreName());
        verify(storeAccountDomain).batchQueryStoreByAccountIds(List.of(100L));
    }

    @Test
    @DisplayName("无关联门店返回空列表")
    void batchQueryByAccountIds_returnsEmptyListWhenNoStore() {
        when(storeAccountDomain.batchQueryStoreByAccountIds(List.of(100L))).thenReturn(Map.of());
        StoreAccountFacadeImpl facade = new StoreAccountFacadeImpl();
        ReflectionTestUtils.setField(facade, "storeAccountDomain", storeAccountDomain);

        List<StoreAccountRelationRpcVO> result = facade.batchQueryByAccountIds(
                StoreAccountBatchRpcQuery.of(List.of(100L)));

        assertTrue(result.isEmpty());
    }
}
