package com.newzkl.platform.base.biz.store.application;

import com.newzkl.platform.base.biz.store.application.service.provider.StoreAccountFacadeImpl;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.impl.StoreAccountDomainImpl;
import com.newzkl.platform.base.biz.store.facade.StoreAccountFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountPaySaveReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountSaveReq;
import com.newzkl.platform.base.biz.store.model.dto.StoreAccount;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class StoreAccountRegistrationTest {
    private final StoreAccountRepository accounts = mock(StoreAccountRepository.class);
    private final StoreRepository stores = mock(StoreRepository.class);
    private final StoreAccountSaveReq req = new StoreAccountSaveReq();
    private final StoreAccountPaySaveReq payment = new StoreAccountPaySaveReq();
    private StoreAccountFacade facade;

    @BeforeEach
    void setUp() {
        StoreAccountFacadeImpl provider = new StoreAccountFacadeImpl();
        provider.setStoreAccountDomain(new StoreAccountDomainImpl(accounts, stores, null));
        facade = provider;
        req.setStoreId(31L);
        req.setAccountId(71L);
        payment.setStoreId(31L);
        payment.setAccountId(71L);
        payment.setPayAmount(Money.of("9.80"));
        StoreDTO store = new StoreDTO();
        store.setChannelId(51L);
        when(stores.store(argThat(q -> Long.valueOf(31L).equals(q.getId())))).thenReturn(store);
    }

    @Test
    void missingStoreFailsRegistrationOnly() {
        req.setStoreId(32L);
        payment.setStoreId(32L);
        assertThrows(BusinessException.class, () -> facade.bindOnRegistration(req));
        facade.createStoreAccount(req);
        facade.storeAccountPayEvent(payment);
        verify(accounts, never()).createStoreAccount(any());
    }

    @Test
    void insertFailurePropagatesOnRegistrationOnly() {
        RuntimeException failure = new IllegalStateException("insert failed");
        doThrow(failure).when(accounts).createStoreAccount(any());
        assertSame(failure, assertThrows(RuntimeException.class, () -> facade.bindOnRegistration(req)));
        facade.createStoreAccount(req);
        facade.storeAccountPayEvent(payment);
        verify(accounts, times(3)).createStoreAccount(any());
        verify(accounts, never()).refreshStoreAccountCache(any());
    }

    @Test
    void firstStoreIsDefaultWithoutPayment() {
        facade.bindOnRegistration(req);
        StoreAccount row = inserted();
        assertEquals(71L, row.getAccountId());
        assertEquals(31L, row.getStoreId());
        assertEquals(51L, row.getChannelId());
        assertEquals(YesOrNo.YES, row.getIsDefault());
        assertNull(row.getLastPayTime());
        assertNull(row.getLastPayAmount());
        verify(accounts).refreshStoreAccountCache(71L);
    }

    @Test
    void laterStoreDoesNotReplaceDefault() {
        when(accounts.exists(argThat(q -> q.getStoreIdList() == null && Long.valueOf(71L).equals(q.getAccountId()))))
                .thenReturn(true);
        facade.bindOnRegistration(req);
        assertEquals(YesOrNo.NO, inserted().getIsDefault());
        verify(accounts, never()).updateStoreAccount(any());
    }

    @Test
    void repeatBindingIsIgnoredAndPaymentOnlyRefreshesPaymentFields() {
        when(accounts.exists(argThat(q -> List.of(31L).equals(q.getStoreIdList())
                && Long.valueOf(71L).equals(q.getAccountId())))).thenReturn(true);
        facade.bindOnRegistration(req);
        verify(accounts, never()).updateStoreAccount(any());
        StoreAccount bound = new StoreAccount();
        bound.setId(91L);
        when(accounts.storeAccount(any())).thenReturn(bound);
        facade.storeAccountPayEvent(payment);
        verify(accounts, never()).createStoreAccount(any());
        verify(accounts).updateStoreAccount(argThat(row -> Long.valueOf(91L).equals(row.getId())
                && row.getLastPayTime() != null && payment.getPayAmount().equals(row.getLastPayAmount())
                && row.getIsDefault() == null));
    }

    @Test
    void firstPaymentStillCreatesBinding() {
        facade.storeAccountPayEvent(payment);
        StoreAccount row = inserted();
        assertEquals(YesOrNo.YES, row.getIsDefault());
        assertEquals(payment.getPayAmount(), row.getLastPayAmount());
        assertNotNull(row.getLastPayTime());
    }

    private StoreAccount inserted() {
        ArgumentCaptor<StoreAccount> captor = ArgumentCaptor.forClass(StoreAccount.class);
        verify(accounts).createStoreAccount(captor.capture());
        return captor.getValue();
    }
}
