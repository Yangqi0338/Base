package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreAccountDAO;
import com.newzkl.platform.base.biz.store.model.dto.StoreAccount;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class StoreAccountInsertTest {
    @Test
    void noInsertedRowIsAWriteFailure() {
        StoreAccountRepositoryImpl repository = new StoreAccountRepositoryImpl(mock(StoreAccountDAO.class));
        assertThrows(BusinessException.class, () -> repository.createStoreAccount(new StoreAccount()));
    }
}
