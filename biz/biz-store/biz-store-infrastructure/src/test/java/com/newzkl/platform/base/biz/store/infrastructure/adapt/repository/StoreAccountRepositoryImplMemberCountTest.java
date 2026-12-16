package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreAccountDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreAccountDO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoreAccountRepositoryImplMemberCountTest {

    @Mock
    private StoreAccountDAO storeAccountDAO;

    @Test
    void countsDistinctValidMembersPerStore() {
        StoreAccountRepositoryImpl repository = new StoreAccountRepositoryImpl(storeAccountDAO);
        when(storeAccountDAO.selectList(any())).thenReturn(List.of(
                row(1L, 100L, CommonEnum.YesOrNo.NO),
                row(1L, 100L, CommonEnum.YesOrNo.NO),
                row(1L, 101L, null),
                row(1L, 102L, CommonEnum.YesOrNo.YES),
                row(2L, 200L, CommonEnum.YesOrNo.NO)));

        Map<Long, Integer> counts = repository.storeMemberCount(List.of(1L, 2L, 3L));

        assertEquals(2, counts.get(1L));
        assertEquals(1, counts.get(2L));
    }

    private StoreAccountDO row(Long storeId, Long accountId, CommonEnum.YesOrNo relationType) {
        StoreAccountDO row = new StoreAccountDO();
        row.setStoreId(storeId);
        row.setAccountId(accountId);
        row.setRelationType(relationType);
        return row;
    }
}
