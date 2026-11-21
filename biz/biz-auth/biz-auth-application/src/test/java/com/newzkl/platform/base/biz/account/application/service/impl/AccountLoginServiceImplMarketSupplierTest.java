package com.newzkl.platform.base.biz.account.application.service.impl;

import com.newzkl.platform.base.biz.auth.model.oauth.req.LoginReq;
import com.newzkl.platform.base.biz.auth.model.oauth.req.RegisterReq;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.IdentityRegisterRpcReq;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

class AccountLoginServiceImplMarketSupplierTest {

    private static final Long SUPPLIER_ID = 20L;

    @Test
    void loginRegisterFallbackCopiesMarketSupplierId() {
        LoginReq loginReq = new LoginReq();
        loginReq.setMarketSupplierId(SUPPLIER_ID);
        AccountLoginServiceImpl service = mock(AccountLoginServiceImpl.class, CALLS_REAL_METHODS);

        RegisterReq registerReq = ReflectionTestUtils.invokeMethod(service, "buildRegisterReq", loginReq);

        assertEquals(SUPPLIER_ID, registerReq.getMarketSupplierId());
    }

    @Test
    void registerRequestTransfersMarketSupplierIdToRpcContract() {
        RegisterReq registerReq = new RegisterReq();
        registerReq.setMarketSupplierId(SUPPLIER_ID);

        IdentityRegisterRpcReq rpcReq = TransferUtils.transfer(registerReq, IdentityRegisterRpcReq.class);

        assertEquals(SUPPLIER_ID, rpcReq.getMarketSupplierId());
    }
}
