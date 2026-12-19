package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreBriefVO;
import com.newzkl.platform.base.biz.store.facade.StoreAccountFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountRelationRpcVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 账号域门店端口批量查询测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账号域门店端口批量查询")
class StoreApiImplBatchStoreTest {

    @Mock
    private StoreAccountFacade storeAccountFacade;

    @Test
    @DisplayName("按账号批量映射会员关联门店")
    void storeBriefByAccountIds_mapsRelationToBrief() {
        StoreAccountRelationRpcVO relation = new StoreAccountRelationRpcVO();
        relation.setAccountId(100L);
        relation.setStoreId(200L);
        relation.setStoreName("一号门店");
        when(storeAccountFacade.batchQueryByAccountIds(any(StoreAccountBatchRpcQuery.class)))
                .thenReturn(List.of(relation));
        StoreApiImpl storeApi = new StoreApiImpl();
        ReflectionTestUtils.setField(storeApi, "storeAccountFacade", storeAccountFacade);

        Map<Long, StoreBriefVO> result = storeApi.storeBriefByAccountIds(List.of(100L));

        assertEquals(1, result.size());
        assertEquals(200L, result.get(100L).getId());
        assertEquals("一号门店", result.get(100L).getName());
        ArgumentCaptor<StoreAccountBatchRpcQuery> captor = ArgumentCaptor.forClass(StoreAccountBatchRpcQuery.class);
        verify(storeAccountFacade).batchQueryByAccountIds(captor.capture());
        assertEquals(List.of(100L), captor.getValue().getAccountIdList());
    }

    @Test
    @DisplayName("空账号列表不调用门店 Facade")
    void storeBriefByAccountIds_emptyAccountIdsSkipsFacade() {
        StoreApiImpl storeApi = new StoreApiImpl();
        ReflectionTestUtils.setField(storeApi, "storeAccountFacade", storeAccountFacade);

        Map<Long, StoreBriefVO> result = storeApi.storeBriefByAccountIds(List.of());

        assertTrue(result.isEmpty());
        verifyNoInteractions(storeAccountFacade);
    }
}
