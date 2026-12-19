package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreAccountDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreAccountDO;
import com.newzkl.platform.base.biz.store.model.dto.StoreAccount;
import com.newzkl.platform.base.biz.store.model.query.StoreAccountQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 门店客户关系批量查询测试
 */
@ExtendWith(MockitoExtension.class)
class StoreAccountRepositoryImplBatchQueryTest {

    @Mock
    private StoreAccountDAO storeAccountDAO;

    @Test
    void listDefaultByAccountIds_returnsEmptyWithoutQueryWhenAccountIdsEmpty() {
        StoreAccountRepositoryImpl repository = new StoreAccountRepositoryImpl(storeAccountDAO);

        List<StoreAccount> result = repository.listDefaultByAccountIds(List.of());

        assertTrue(result.isEmpty());
        verifyNoInteractions(storeAccountDAO);
    }

    @Test
    void listDefaultByAccountIds_queriesDefaultStoreRelations() {
        StoreAccountDO row = new StoreAccountDO();
        row.setAccountId(100L);
        row.setStoreId(200L);
        ArgumentCaptor<StoreAccountQuery> queryCaptor = ArgumentCaptor.forClass(StoreAccountQuery.class);
        when(storeAccountDAO.getLw(queryCaptor.capture())).thenReturn(null);
        when(storeAccountDAO.selectList(isNull())).thenReturn(List.of(row));
        StoreAccountRepositoryImpl repository = new StoreAccountRepositoryImpl(storeAccountDAO);

        List<StoreAccount> result = repository.listDefaultByAccountIds(List.of(100L));

        assertEquals(1, result.size());
        assertEquals(100L, result.getFirst().getAccountId());
        assertEquals(200L, result.getFirst().getStoreId());
        assertEquals(CommonEnum.YesOrNo.YES, queryCaptor.getValue().getIsDefault());
        assertEquals(List.of(100L), queryCaptor.getValue().getAccountIdList());
    }
}
