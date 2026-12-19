package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountPhoneRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 门店账号出站端口测试
 */
@DisplayName("门店账号出站端口")
class AccountApiImplTest {

    @Test
    @DisplayName("按手机号委托账号Facade查询")
    void queryAccountIdsByPhone_delegatesToFacade() {
        AccountFacade facade = mock(AccountFacade.class);
        AccountApiImpl api = api(facade);
        when(facade.queryAccountIdsByPhone(any(AccountPhoneRpcQuery.class))).thenReturn(List.of(100L, 200L));

        List<Long> ids = api.queryAccountIdsByPhone("15000009981");

        assertEquals(List.of(100L, 200L), ids);
        verify(facade).queryAccountIdsByPhone(any(AccountPhoneRpcQuery.class));
    }

    @Test
    @DisplayName("手机号为空时返回空集合且不调用远程")
    void queryAccountIdsByPhone_skipsBlankPhone() {
        AccountFacade facade = mock(AccountFacade.class);
        AccountApiImpl api = api(facade);

        List<Long> ids = api.queryAccountIdsByPhone(" ");

        assertTrue(ids.isEmpty());
        verify(facade, never()).queryAccountIdsByPhone(any());
    }

    @Test
    @DisplayName("批量查询账号映射手机号与最近登录时间")
    void queryAccountsByIds_mapsPhoneAndLastLoginTime() {
        AccountFacade facade = mock(AccountFacade.class);
        AccountApiImpl api = api(facade);
        LocalDateTime loginTime = LocalDateTime.of(2026, 11, 12, 15, 35, 29);
        AccountGroupVO vo = new AccountGroupVO();
        vo.setId(100L);
        vo.setPhone("15000009981");
        vo.setLastLoginTime(loginTime);
        when(facade.listAccountByIds(any(AccountIdListRpcQuery.class))).thenReturn(List.of(vo));

        Map<Long, AccountInfo> result = api.queryAccountsByIds(List.of(100L));

        assertEquals(1, result.size());
        AccountInfo info = result.get(100L);
        assertEquals("15000009981", info.getPhone());
        assertEquals(loginTime, info.getLastLoginTime());
    }

    @Test
    @DisplayName("账号ID为空时返回空Map且不调用远程")
    void queryAccountsByIds_skipsEmptyIds() {
        AccountFacade facade = mock(AccountFacade.class);
        AccountApiImpl api = api(facade);

        Map<Long, AccountInfo> result = api.queryAccountsByIds(List.of());

        assertTrue(result.isEmpty());
        verify(facade, never()).listAccountByIds(any(AccountIdListRpcQuery.class));
    }

    private AccountApiImpl api(AccountFacade facade) {
        AccountApiImpl api = new AccountApiImpl();
        ReflectionTestUtils.setField(api, "accountFacade", facade);
        return api;
    }
}
