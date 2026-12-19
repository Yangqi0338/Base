package com.newzkl.platform.base.biz.store.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.action.cmd.StoreCmd;
import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.biz.store.model.res.StoreSearchRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 门店分页控制器契约与兼容测试
 */
@DisplayName("门店控制器分页契约")
class StoreControllerStorePageTest {

    @Test
    @DisplayName("storePage 委托应用服务执行列表富化")
    void storePage_shouldDelegateToStoreService() {
        StoreDomain storeDomain = mock(StoreDomain.class);
        StoreService storeService = mock(StoreService.class);
        StoreController controller = new StoreController(storeDomain, storeService);
        StoreQuery query = new StoreQuery();
        Page<StoreRes> page = new Page<>(1, 10);
        when(storeService.storePage(query)).thenReturn(page);

        PlatformResult<Page<StoreRes>> result = controller.storePage(query);

        assertSame(page, result.getData());
        verify(storeService).storePage(query);
        verify(storeDomain, never()).storePage(any());
    }

    @Test
    @DisplayName("storeSearchPage 保持领域搜索路径与原出参")
    void storeSearchPage_shouldKeepOriginalPathAndFields() {
        StoreDomain storeDomain = mock(StoreDomain.class);
        StoreService storeService = mock(StoreService.class);
        StoreController controller = new StoreController(storeDomain, storeService);
        StoreQuery query = new StoreQuery();
        Page<StoreSearchRes> page = new Page<>(1, 10);
        when(storeDomain.storeSearchPage(query)).thenReturn(page);

        PlatformResult<Page<StoreSearchRes>> result = controller.storeSearchPage(query);

        assertSame(page, result.getData());
        verify(storeDomain).storeSearchPage(query);
        verify(storeService, never()).storePage(any());
        Set<String> fields = Arrays.stream(StoreSearchRes.class.getDeclaredFields())
                .map(Field::getName).collect(Collectors.toSet());
        assertEquals(Set.of("name", "logo", "channelId", "totalCustomers", "fanNumber"), fields);
    }

    @Test
    @DisplayName("门店列表不新增状态与描述字段并保留权限注解")
    void contract_shouldExposeExpectedFieldsAndKeepAnnotations() throws NoSuchMethodException {
        Set<String> storeResFields = Arrays.stream(StoreRes.class.getDeclaredFields())
                .map(Field::getName).collect(Collectors.toSet());
        assertFalse(storeResFields.contains("status"));
        assertFalse(storeResFields.contains("state"));
        assertFalse(storeResFields.contains("description"));
        assertFalse(storeResFields.contains("loginPasswordSet"));
        assertFalse(storeResFields.contains("bankName"));
        assertFalse(storeResFields.contains("bankBranchName"));
        assertTrue(storeResFields.containsAll(Set.of("phone", "lastLoginTime", "selfOperated",
                "listedGoodsCount", "payOrderCount", "totalPayAmount", "totalCustomers",
                "purchaseBalance", "bankNo", "userStatus", "accountName")));

        Method storePage = StoreController.class.getMethod("storePage", StoreQuery.class);
        PostMapping mapping = storePage.getAnnotation(PostMapping.class);
        assertEquals("storePage", mapping.value()[0]);
        FuncPermission funcPermission = StoreController.class.getAnnotation(FuncPermission.class);
        assertEquals("门店", funcPermission.value());
        assertFalse(StoreController.class.getDeclaredMethods().length == 0);
        assertEquals("storeEdit", StoreController.class.getMethod("storeEdit", StoreCmd.Edit.class)
                .getAnnotation(PostMapping.class).value()[0]);
    }
}
