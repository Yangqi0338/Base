package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementActivateRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;
import com.newzkl.platform.base.biz.account.model.entitlement.req.EntitlementActivateReq;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账号权益契约实现测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账号权益契约")
class AccountEntitlementFacadeProviderTest {

    @Mock
    private AccountEntitlementDomain entitlementDomain;

    @InjectMocks
    private AccountEntitlementFacadeProvider provider;

    @Test
    @DisplayName("激活命令透传并返回权益")
    void shouldActivate() {
        when(entitlementDomain.activate(any())).thenReturn(entitlement());
        AccountEntitlementActivateRpcReq req = activateReq();

        AccountEntitlementRpcVO vo = provider.activate(req);

        assertEquals(1L, vo.getId());
        assertEquals(1L, vo.getLevelId());
        assertEquals(EntitlementEnum.State.ACTIVE, vo.getState());
        ArgumentCaptor<EntitlementActivateReq> captor = ArgumentCaptor.forClass(EntitlementActivateReq.class);
        verify(entitlementDomain).activate(captor.capture());
        assertEquals(100L, captor.getValue().getAccountId());
        assertEquals(720, captor.getValue().getValidityHours());
    }

    @Test
    @DisplayName("无生效权益返回 null")
    void shouldReturnNullWhenNoCurrent() {
        when(entitlementDomain.current(any(), any(), any())).thenReturn(null);
        AccountEntitlementRpcQuery query = new AccountEntitlementRpcQuery();
        query.setAccountId(100L);
        query.setClient(AccountEnum.Client.SUPPLIER);
        query.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);

        assertNull(provider.current(query));
    }

    @Test
    @DisplayName("当前权益列表映射")
    void shouldListCurrent() {
        when(entitlementDomain.currentList(100L, AccountEnum.Client.SUPPLIER)).thenReturn(List.of(entitlement()));
        AccountEntitlementListRpcQuery query = new AccountEntitlementListRpcQuery();
        query.setAccountId(100L);
        query.setClient(AccountEnum.Client.SUPPLIER);

        List<AccountEntitlementRpcVO> list = provider.currentList(query);

        assertEquals(1, list.size());
        assertEquals(1L, list.get(0).getPackageId());
    }

    private AccountEntitlementActivateRpcReq activateReq() {
        AccountEntitlementActivateRpcReq req = new AccountEntitlementActivateRpcReq();
        req.setAccountId(100L);
        req.setClient(AccountEnum.Client.SUPPLIER);
        req.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        req.setLevelId(1L);
        req.setPackageId(1L);
        req.setValidityHours(720);
        req.setOrderNo("PAY001");
        return req;
    }

    private EntitlementVO entitlement() {
        EntitlementVO entitlement = new EntitlementVO();
        entitlement.setId(1L);
        entitlement.setAccountId(100L);
        entitlement.setClient(AccountEnum.Client.SUPPLIER);
        entitlement.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        entitlement.setLevelId(1L);
        entitlement.setPackageId(1L);
        entitlement.setStartTime(LocalDateTime.now());
        entitlement.setEndTime(LocalDateTime.now().plusHours(720));
        entitlement.setState(EntitlementEnum.State.ACTIVE);
        return entitlement;
    }
}
