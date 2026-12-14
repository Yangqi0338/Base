package com.newzkl.platform.base.biz.tenant.action.filter;

import com.newzkl.platform.base.biz.tenant.action.config.DefaultTenantLineHandler;
import com.newzkl.platform.base.biz.tenant.action.config.TenantTableRegistry;
import com.newzkl.platform.base.biz.tenant.domain.TenantDomain;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.biz.tenant.infrastructure.config.TenantInitProperties;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TenantContextFilterTest {
    private final TenantDomain domain = mock(TenantDomain.class);
    private final TenantInitProperties config = new Binder(new MapConfigurationPropertySource(
            Map.of("platform.tenant.ignore-domains[0]", "admin.example.com")))
            .bind("platform.tenant", TenantInitProperties.class).orElseGet(TenantInitProperties::new);
    private final TenantContextFilter filter = new TenantContextFilter(domain, config);

    @AfterEach
    void clear() {
        TenantContext.clear();
        SecurityContextHolder.remove();
    }

    @Test
    void managementDomainIgnoresSqlButKeepsOwnershipAndRestoresNestedScope() throws Exception {
        when(domain.resolveClientId("admin.example.com")).thenReturn(10L);
        TenantTableRegistry registry = mock(TenantTableRegistry.class);
        when(registry.isTenantTable("supplier")).thenReturn(true);
        DefaultTenantLineHandler handler = new DefaultTenantLineHandler(registry);
        filter.doFilter(request("admin.example.com:8443"), new MockHttpServletResponse(), (req, res) -> {
            assertTrue(handler.ignoreTable("supplier"));
            assertEquals(10L, TenantContext.get());
            TenantContext.runWithTenant(20L, () -> {
                assertFalse(handler.ignoreTable("supplier"));
                assertEquals("20", handler.getTenantId().toString());
            });
            assertTrue(TenantContext.isIgnore());
        });
        assertFalse(TenantContext.isIgnore());
        assertNull(TenantContext.get());
    }

    @Test
    void noImplicitMatchOrUnconfiguredExemption() throws Exception {
        checkScoped(filter, request("admin.example.com.other"));
        checkScoped(new TenantContextFilter(domain, new TenantInitProperties()), request("admin.example.com"));
    }

    @Test
    void configuredDomainAppliesWithoutLoginOrRequestPathConditions() throws Exception {
        MockHttpServletRequest request = request("admin.example.com");
        request.setRequestURI("/openapi/v1/spus/supplier/page");
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            assertTrue(TenantContext.isIgnore());
            TenantContext.runWithTenant(20L, () -> assertFalse(TenantContext.isIgnore()));
            assertTrue(TenantContext.isIgnore());
        });
    }

    @Test
    void supplierRegistrationKeepsResolvedDomainTenant() throws Exception {
        when(domain.resolveClientId("supplier.example.com")).thenReturn(20L);
        MockHttpServletRequest request = request("admin.example.com");
        request.addHeader("X-Platform-Domain", "supplier.example.com:443");
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            assertFalse(TenantContext.isIgnore());
            assertEquals(20L, TenantContext.get());
        });
    }

    @Test
    void ipMappingStillWorksAndDoesNotEnableExemption() throws Exception {
        config.getIpTenantMapping().put("127.0.0.1", 30L);
        filter.doFilter(request("127.0.0.1:9002"), new MockHttpServletResponse(), (req, res) -> {
            assertEquals(30L, TenantContext.get());
            assertFalse(TenantContext.isIgnore());
        });
    }

    @Test
    void clearsIgnoreAfterException() {
        assertThrows(ServletException.class, () -> filter.doFilter(request("ADMIN.EXAMPLE.COM"),
                new MockHttpServletResponse(), (req, res) -> {
                    assertTrue(TenantContext.isIgnore());
                    throw new ServletException("test");
                }));
        assertFalse(TenantContext.isIgnore());
        assertNull(TenantContext.get());
    }

    private void checkScoped(TenantContextFilter target, MockHttpServletRequest request) throws Exception {
        target.doFilter(request, new MockHttpServletResponse(), (req, res) -> assertFalse(TenantContext.isIgnore()));
    }

    private MockHttpServletRequest request(String host) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/audit/supplier/page");
        request.addHeader("Host", host);
        return request;
    }
}
