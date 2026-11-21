package com.newzkl.platform.base.biz.account.application.service.policy.identity;

import com.newzkl.platform.base.biz.account.domain.adapt.api.DeveloperApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.FinanceConfigApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.ChannelRepository;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.model.auth.req.IdentityCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChannelIdentityPolicyMarketSupplierTest {

    private static final Long SUPPLIER_ID = 20L;

    private AccountRepository accountRepository;
    private FinanceConfigApi financeConfigApi;
    private ChannelClientDomain channelDomain;
    private MarketApi marketApi;
    private ChannelIdentityPolicy policy;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        financeConfigApi = mock(FinanceConfigApi.class);
        channelDomain = mock(ChannelClientDomain.class);
        marketApi = mock(MarketApi.class);
        DictApi dictApi = mock(DictApi.class);
        when(dictApi.getChannelServiceFee()).thenReturn(new TreeMap<>());
        policy = new ChannelIdentityPolicy(channelDomain, mock(ChannelRepository.class), accountRepository,
                dictApi, financeConfigApi, mock(StoreApi.class), mock(DeveloperApi.class), marketApi);
    }

    @Test
    void validMarketSupplierIsCheckedBeforeChannelInitialization() {
        when(accountRepository.account(null, SUPPLIER_ID)).thenReturn(account(AccountEnum.Identity.SUPPLIER));

        policy.customRegister(request(SUPPLIER_ID));

        verify(accountRepository).account(null, SUPPLIER_ID);
        verify(marketApi).bindSupplierMarkets(100L, SUPPLIER_ID);
    }

    @Test
    void missingMarketSupplierStopsRegistration() {
        when(accountRepository.account(null, SUPPLIER_ID)).thenReturn(null);

        assertThrows(BusinessException.class, () -> policy.customRegister(request(SUPPLIER_ID)));

        verify(financeConfigApi, never()).saveChannelChargeConfig(any());
        verify(channelDomain, never()).channelCustomSave(any());
    }

    @Test
    void nonSupplierAccountStopsRegistration() {
        when(accountRepository.account(null, SUPPLIER_ID)).thenReturn(account(AccountEnum.Identity.CHANNEL));

        assertThrows(BusinessException.class, () -> policy.customRegister(request(SUPPLIER_ID)));

        verify(financeConfigApi, never()).saveChannelChargeConfig(any());
        verify(channelDomain, never()).channelCustomSave(any());
    }

    @Test
    void supplierInviteAloneDoesNotTriggerMarketSupplierLookup() {
        IdentityCustomSaveReq req = request(null);
        req.setInviteAccountId(SUPPLIER_ID);
        req.setInviteIdentityList(AccountEnum.Identity.SUPPLIER.getCodeStr());

        policy.customRegister(req);

        verify(accountRepository, never()).account(null, SUPPLIER_ID);
        verify(marketApi, never()).bindSupplierMarkets(any(), any());
    }

    private IdentityCustomSaveReq request(Long supplierId) {
        IdentityCustomSaveReq req = new IdentityCustomSaveReq();
        req.setId(100L);
        req.setRegisterOnce(false);
        req.setMarketSupplierId(supplierId);
        return req;
    }

    private AccountVO account(AccountEnum.Identity identity) {
        AccountVO account = new AccountVO();
        account.setId(SUPPLIER_ID);
        account.setIdentityList(identity.getCodeStr());
        return account;
    }
}
