package com.newzkl.platform.base.biz.account.application.service.impl;

import com.newzkl.platform.base.biz.auth.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.auth.domain.adapt.api.AccountEntitlementApi;
import com.newzkl.platform.base.biz.auth.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.auth.domain.adapt.api.WxApi;
import com.newzkl.platform.base.biz.auth.domain.adapt.repository.AccountLoginRepository;
import com.newzkl.platform.base.biz.auth.model.assembler.LoginAssembler;
import com.newzkl.platform.base.biz.auth.model.oauth.dto.EntitlementDTO;
import com.newzkl.platform.base.biz.auth.model.oauth.res.LoginRes;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 登录态服务套餐回填测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("登录态服务套餐")
class AccountLoginServicePackageFillTest {

    private static final Long ACCOUNT_ID = 100L;

    @Mock
    private AccountLoginRepository accountLoginRepository;

    @Mock
    private LoginAssembler loginAssembler;

    @Mock
    private AccountApi accountApi;

    @Mock
    private SupplierApi supplierApi;

    @Mock
    private AccountEntitlementApi accountEntitlementApi;

    @Mock
    private WxApi wxApi;

    @InjectMocks
    private AccountLoginServiceImpl accountLoginService;

    @Test
    @DisplayName("已开通供应商回填权益名称与到期时间")
    void shouldFillActiveServicePackage() {
        when(supplierApi.supplier(ACCOUNT_ID)).thenReturn(supplier());
        LocalDateTime expireTime = LocalDateTime.now().plusYears(1);
        EntitlementDTO servicePackage = new EntitlementDTO();
        servicePackage.setEntitlementName("企业服务年包");
        servicePackage.setExpireTime(expireTime);
        when(accountEntitlementApi.currentEntitlement(ACCOUNT_ID, AccountEnum.Client.SUPPLIER))
                .thenReturn(servicePackage);

        LoginRes loginRes = new LoginRes();
        accountLoginService.accountFill(loginRes, ACCOUNT_ID, AccountEnum.Client.SUPPLIER);

        assertEquals("企业服务年包", loginRes.getEntitlementName());
        assertEquals(expireTime, loginRes.getEntitlementExpireTime());
    }

    @Test
    @DisplayName("无生效权益时权益名称与到期时间为空")
    void shouldFillNoneWhenNoEntitlement() {
        when(supplierApi.supplier(ACCOUNT_ID)).thenReturn(supplier());
        when(accountEntitlementApi.currentEntitlement(ACCOUNT_ID, AccountEnum.Client.SUPPLIER)).thenReturn(null);

        LoginRes loginRes = new LoginRes();
        accountLoginService.accountFill(loginRes, ACCOUNT_ID, AccountEnum.Client.SUPPLIER);

        assertNull(loginRes.getEntitlementName());
        assertNull(loginRes.getEntitlementExpireTime());
    }

    @Test
    @DisplayName("权益查询异常时为空且不阻断登录")
    void shouldFillNoneWhenQueryFails() {
        when(supplierApi.supplier(ACCOUNT_ID)).thenReturn(supplier());
        when(accountEntitlementApi.currentEntitlement(ACCOUNT_ID, AccountEnum.Client.SUPPLIER))
                .thenThrow(new RuntimeException("db down"));

        LoginRes loginRes = new LoginRes();
        assertDoesNotThrow(() -> accountLoginService.accountFill(
                loginRes, ACCOUNT_ID, AccountEnum.Client.SUPPLIER));

        assertNull(loginRes.getEntitlementName());
        assertNull(loginRes.getEntitlementExpireTime());
    }

    @Test
    @DisplayName("非供应商端不回填权益")
    void shouldSkipForOtherClient() {
        LoginRes loginRes = new LoginRes();

        accountLoginService.accountFill(loginRes, ACCOUNT_ID, AccountEnum.Client.CHANNEL);

        assertNull(loginRes.getEntitlementName());
        assertNull(loginRes.getEntitlementExpireTime());
        verifyNoInteractions(supplierApi, accountEntitlementApi);
    }

    /**
     * 构造供应商视图
     *
     * @return 供应商视图
     */
    private SupplierOutVO supplier() {
        SupplierOutVO supplier = new SupplierOutVO();
        supplier.setState(SupplierEnum.State.NORMAL);
        return supplier;
    }
}
