package com.newzkl.platform.base.biz.account.action.interceptor;

import com.newzkl.platform.base.biz.account.action.config.EntitlementProperties;
import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.action.auth.EntitlementFree;
import com.newzkl.platform.base.common.ddd.action.auth.RequireEntitlement;
import com.newzkl.platform.base.common.ddd.model.constant.EntitlementErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 供应商权益门禁拦截器测试
 *
 * <p>覆盖默认拒绝、生效权益放行、注解放行、配置白名单、平台端与 facade 跳过、观察与关闭模式、
 * 最低等级校验</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("供应商权益门禁")
class SupplierEntitlementInterceptorTest {

    private static final Long ACCOUNT_ID = 100L;

    @Mock
    private AccountEntitlementDomain accountEntitlementDomain;

    @Mock
    private LevelDomain levelDomain;

    @InjectMocks
    private SupplierEntitlementInterceptor interceptor;

    @BeforeEach
    void setUp() {
        EntitlementProperties.gateMode = EntitlementEnum.GateMode.ENFORCE;
        EntitlementProperties.freeUrls = new ArrayList<>(List.of("/auth/**", "/error"));
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, AccountEnum.Client.SUPPLIER.getCode());
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, String.valueOf(ACCOUNT_ID));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
        EntitlementProperties.gateMode = EntitlementEnum.GateMode.ENFORCE;
        EntitlementProperties.freeUrls = new ArrayList<>(List.of("/auth/**", "/error"));
    }

    @Test
    @DisplayName("无生效权益时拒绝业务接口")
    void shouldRejectWhenNoEntitlement() {
        when(accountEntitlementDomain.current(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> preHandle("/goods/spu/page", method("business")));

        assertEquals(EntitlementErrorCode.ENTITLEMENT_REQUIRED.getCode(), ex.getCode());
        assertEquals("请先开通企业服务套餐", ex.getMessage());
    }

    @Test
    @DisplayName("存在生效权益时放行")
    void shouldPassWhenEntitlementActive() {
        when(accountEntitlementDomain.current(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(entitlement());

        assertTrue(preHandle("/goods/spu/page", method("business")));
    }

    @Test
    @DisplayName("@EntitlementFree 方法直接放行")
    void shouldPassWhenMethodFree() {
        assertTrue(preHandle("/goods/spu/page", method("free")));
        verifyNoInteractions(accountEntitlementDomain, levelDomain);
    }

    @Test
    @DisplayName("@EntitlementFree 类下所有接口放行")
    void shouldPassWhenClassFree() throws NoSuchMethodException {
        Method method = FreeController.class.getMethod("business");
        assertTrue(preHandle("/goods/spu/page", new HandlerMethod(new FreeController(), method)));
        verifyNoInteractions(accountEntitlementDomain, levelDomain);
    }

    /**
     * 执行门禁
     *
     * @param uri     请求路径
     * @param handler 目标处理器
     * @return 是否放行
     */
    private boolean preHandle(String uri, HandlerMethod handler) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        return interceptor.preHandle(request, new MockHttpServletResponse(), handler);
    }

    @Test
    @DisplayName("配置白名单路径放行")
    void shouldPassWhenConfiguredFreeUrl() {
        EntitlementProperties.freeUrls = new ArrayList<>(List.of("/goods/open/**"));

        assertTrue(preHandle("/goods/open/list", method("business")));
        verifyNoInteractions(accountEntitlementDomain, levelDomain);
    }

    @Test
    @DisplayName("配置白名单不得绕过显式权益要求")
    void shouldNotBypassRequirementByConfiguredFreeUrl() {
        EntitlementProperties.freeUrls = new ArrayList<>(List.of("/goods/spu/**"));
        when(accountEntitlementDomain.current(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> preHandle("/goods/spu/page", method("levelTwo")));

        assertEquals(EntitlementErrorCode.ENTITLEMENT_REQUIRED.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("平台端不进入供应商门禁")
    void shouldSkipForPlatformClient() {
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, AccountEnum.Client.ADMIN.getCode());

        assertTrue(preHandle("/goods/spu/page", method("business")));
        verifyNoInteractions(accountEntitlementDomain, levelDomain);
    }

    @Test
    @DisplayName("内部 facade 调用跳过门禁")
    void shouldSkipForFacade() {
        SecurityContextHolder.set(TokenConstants.FACADE, Boolean.TRUE);

        assertTrue(preHandle("/goods/spu/page", method("business")));
        verifyNoInteractions(accountEntitlementDomain, levelDomain);
    }

    @Test
    @DisplayName("未登录请求不进入供应商门禁")
    void shouldSkipWhenNotLogin() {
        SecurityContextHolder.remove();

        assertTrue(preHandle("/goods/spu/page", method("business")));
        verifyNoInteractions(accountEntitlementDomain, levelDomain);
    }

    @Test
    @DisplayName("LOG 模式只记录不拦截")
    void shouldOnlyLogInLogMode() {
        EntitlementProperties.gateMode = EntitlementEnum.GateMode.LOG;
        when(accountEntitlementDomain.current(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);

        assertDoesNotThrow(() -> assertTrue(preHandle("/goods/spu/page", method("business"))));
        verify(accountEntitlementDomain).current(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
    }

    @Test
    @DisplayName("OFF 模式不执行门禁")
    void shouldSkipInOffMode() {
        EntitlementProperties.gateMode = EntitlementEnum.GateMode.OFF;

        assertTrue(preHandle("/goods/spu/page", method("business")));
        verifyNoInteractions(accountEntitlementDomain, levelDomain);
    }

    @Test
    @DisplayName("最低等级不足时拒绝")
    void shouldRejectWhenLevelBelowMinimum() {
        when(accountEntitlementDomain.current(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(entitlement());
        when(levelDomain.list(any())).thenReturn(List.of(level(1)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> preHandle("/goods/spu/page", method("levelTwo")));

        assertEquals(EntitlementErrorCode.ENTITLEMENT_LEVEL_INSUFFICIENT.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("达到最低等级时放行")
    void shouldPassWhenLevelReachesMinimum() {
        when(accountEntitlementDomain.current(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(entitlement());
        when(levelDomain.list(any())).thenReturn(List.of(level(2)));

        assertTrue(preHandle("/goods/spu/page", method("levelTwo")));
    }

    @Test
    @DisplayName("非 controller 处理器不拦截")
    void shouldSkipNonHandlerMethod() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/goods/spu/page");

        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
        verifyNoInteractions(accountEntitlementDomain, levelDomain);
    }

    /**
     * 执行门禁
     *
     * @param uri    请求路径
     * @param method 目标 controller 方法
     * @return 是否放行
     */
    private boolean preHandle(String uri, Method method) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        return interceptor.preHandle(request, new MockHttpServletResponse(),
                new HandlerMethod(new DemoController(), method));
    }

    /**
     * 取测试 controller 方法
     *
     * @param name 方法名
     * @return 方法
     */
    private Method method(String name) {
        try {
            return DemoController.class.getMethod(name);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * 构造生效权益
     *
     * @return 权益视图
     */
    private EntitlementVO entitlement() {
        EntitlementVO vo = new EntitlementVO();
        vo.setLevelId(1L);
        vo.setState(EntitlementEnum.State.ACTIVE);
        return vo;
    }

    /**
     * 构造权益等级
     *
     * @param value 等级值
     * @return 等级视图
     */
    private LevelRes level(int value) {
        LevelRes level = new LevelRes();
        level.setValue(value);
        return level;
    }

    /**
     * 门禁测试 controller
     */
    static class DemoController {

        /**
         * 默认业务接口
         */
        public void business() {
        }

        /**
         * 放行接口
         */
        @EntitlementFree
        public void free() {
        }

        /**
         * 要求等级 2 的接口
         */
        @RequireEntitlement(minLevel = 2)
        public void levelTwo() {
        }
    }

    /**
     * 整类放行 controller
     */
    @EntitlementFree
    static class FreeController {

        /**
         * 放行接口
         */
        public void business() {
        }
    }
}
