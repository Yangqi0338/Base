package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.application.service.AccountEntitlementService;
import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementActivateRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;
import com.newzkl.platform.base.biz.account.model.entitlement.req.EntitlementActivateReq;
import com.newzkl.platform.base.biz.account.model.entitlement.res.EntitlementRes;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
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

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

    @Mock
    private AccountEntitlementService accountEntitlementService;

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
        assertEquals("企业服务年包", vo.getEntitlementName());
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
    @DisplayName("当前权益展示信息带等级与权益名称")
    void shouldReturnCurrentDetailWithNames() {
        EntitlementRes entitlement = new EntitlementRes();
        entitlement.setId(1L);
        entitlement.setLevelId(1L);
        entitlement.setLevelName("企业服务一级");
        entitlement.setLevelValue(1);
        entitlement.setPackageId(1L);
        entitlement.setEntitlementName("企业服务年包");
        entitlement.setState(EntitlementEnum.State.ACTIVE);
        when(accountEntitlementService.current(100L, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(entitlement);
        AccountEntitlementRpcQuery query = new AccountEntitlementRpcQuery();
        query.setAccountId(100L);
        query.setClient(AccountEnum.Client.SUPPLIER);
        query.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);

        AccountEntitlementRpcVO vo = provider.currentDetail(query);

        assertEquals(1, vo.getLevelValue());
        assertEquals("企业服务一级", vo.getLevelName());
        assertEquals("企业服务年包", vo.getEntitlementName());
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

    @Test
    @DisplayName("激活按账号+端+场景加分布式锁")
    void shouldLockActivationByAccountClientPlan() throws NoSuchMethodException {
        Method activate = AccountEntitlementFacadeProvider.class.getMethod("activate", AccountEntitlementActivateRpcReq.class);
        DistributedLock lock = activate.getAnnotation(DistributedLock.class);

        assertNotNull(lock, "activate 必须声明 @DistributedLock");
        assertEquals("'entitlement:' + #req.accountId + ':' + #req.client + ':' + #req.planType", lock.key());
    }

    private AccountEntitlementActivateRpcReq activateReq() {
        AccountEntitlementActivateRpcReq req = new AccountEntitlementActivateRpcReq();
        req.setAccountId(100L);
        req.setClient(AccountEnum.Client.SUPPLIER);
        req.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        req.setEntitlementName("企业服务年包");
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
        entitlement.setEntitlementName("企业服务年包");
        entitlement.setLevelId(1L);
        entitlement.setPackageId(1L);
        entitlement.setStartTime(LocalDateTime.now());
        entitlement.setEndTime(LocalDateTime.now().plusHours(720));
        entitlement.setState(EntitlementEnum.State.ACTIVE);
        return entitlement;
    }
}
