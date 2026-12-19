package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreAccount;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreAccountRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
/**
 * 会员关联门店批量查询测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员关联门店批量查询")
class StoreAccountDomainImplBatchStoreQueryTest {

    @Mock
    private StoreAccountRepository storeAccountRepository;

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private AccountApi accountApi;

    private StoreAccountDomainImpl storeAccountDomain;

    @BeforeEach
    void setUp() {
        storeAccountDomain = new StoreAccountDomainImpl(storeAccountRepository, storeRepository, accountApi);
    }

    @Test
    @DisplayName("按会员账号批量返回默认关联门店和门店名称")
    void batchQueryStoreByAccountIds_returnsStoreInfoPerMember() {
        StoreAccount relation = relation(1L, 100L, 200L, CommonEnum.YesOrNo.YES);
        when(storeAccountRepository.listDefaultByAccountIds(List.of(100L, 101L))).thenReturn(List.of(relation));
        StoreDTO store = new StoreDTO();
        store.setId(200L);
        store.setName("一号门店");
        when(storeRepository.storeList(any(StoreQuery.class))).thenReturn(List.of(store));

        Map<Long, StoreAccountRes> result = storeAccountDomain.batchQueryStoreByAccountIds(List.of(100L, 101L));

        assertEquals(1, result.size());
        assertEquals(200L, result.get(100L).getStoreId());
        assertEquals("一号门店", result.get(100L).getStoreName());
        ArgumentCaptor<StoreQuery> captor = ArgumentCaptor.forClass(StoreQuery.class);
        verify(storeRepository).storeList(captor.capture());
        assertEquals(List.of(200L), captor.getValue().getIdList());
    }

    @Test
    @DisplayName("空账号列表不触发仓储查询")
    void batchQueryStoreByAccountIds_emptyAccountIdsSkipsRepositories() {
        Map<Long, StoreAccountRes> result = storeAccountDomain.batchQueryStoreByAccountIds(List.of());

        assertTrue(result.isEmpty());
        verifyNoInteractions(storeAccountRepository, storeRepository);
    }

    private StoreAccount relation(Long id, Long accountId, Long storeId, CommonEnum.YesOrNo isDefault) {
        StoreAccount relation = new StoreAccount();
        relation.setId(id);
        relation.setAccountId(accountId);
        relation.setStoreId(storeId);
        relation.setIsDefault(isDefault);
        return relation;
    }
}
