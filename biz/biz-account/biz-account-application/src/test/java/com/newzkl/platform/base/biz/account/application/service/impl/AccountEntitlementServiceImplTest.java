package com.newzkl.platform.base.biz.account.application.service.impl;

import com.newzkl.platform.base.biz.account.domain.adapt.api.PackageInfoApi;
import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import com.newzkl.platform.base.biz.account.model.entitlement.res.EntitlementRes;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账号权益查询编排测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账号权益查询编排")
class AccountEntitlementServiceImplTest {

    @Mock
    private AccountEntitlementDomain entitlementDomain;

    @Mock
    private LevelDomain levelDomain;

    @Mock
    private PackageInfoApi packageInfoApi;

    @InjectMocks
    private AccountEntitlementServiceImpl accountEntitlementService;

    @Test
    @DisplayName("填充等级与套餐信息")
    void shouldFillLevelAndPackageInfo() {
        when(entitlementDomain.current(100L, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(entitlement());
        LevelRes level = new LevelRes();
        level.setId(1L);
        level.setName("企业服务一级");
        level.setValue(1);
        when(levelDomain.list(any())).thenReturn(List.of(level));
        when(packageInfoApi.packageName(1L)).thenReturn("企业服务年包");

        EntitlementRes res = accountEntitlementService.current(100L, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);

        assertEquals(1L, res.getLevelId());
        assertEquals("企业服务一级", res.getLevelName());
        assertEquals(1, res.getLevelValue());
        assertEquals(1L, res.getPackageId());
        assertEquals("企业服务年包", res.getPackageName());
        assertEquals(EntitlementEnum.State.ACTIVE, res.getState());
    }

    @Test
    @DisplayName("无生效权益返回 null 且不查等级与套餐")
    void shouldReturnNullWithoutLookups() {
        when(entitlementDomain.current(any(), any(), any())).thenReturn(null);

        assertNull(accountEntitlementService.current(100L, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE));
        verify(levelDomain, never()).list(any());
        verify(packageInfoApi, never()).packageName(any());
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
