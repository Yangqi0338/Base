package com.newzkl.platform.base.biz.tenant.action.filter;

import cn.hutool.core.util.StrUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.google.common.net.InetAddresses;
import com.newzkl.platform.base.biz.tenant.domain.TenantDomain;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.biz.tenant.infrastructure.config.TenantInitProperties;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

/**
 * 租户上下文过滤器
 *
 * <p>根据请求域名解析租户，供租户 SQL 隔离与供应商注册使用</p>
 *
 * @author KC
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class TenantContextFilter extends OncePerRequestFilter {

    /**
     * 非租户域名的缓存占位值
     */
    private static final long NOT_TENANT = -1L;

    private final TenantDomain tenantDomain;

    private final TenantInitProperties tenantInitProperties;

    /**
     * 域名 -> 租户 ID 缓存，避免每个请求都查 tenant 表
     */
    private final Cache<String, Long> tenantDomainCache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(1))
            .build();

    /**
     * 静态资源、健康检查等请求不参与租户解析
     *
     * @param request 请求
     * @return true=跳过
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (StrUtil.isBlank(path)) {
            return false;
        }
        return path.startsWith("/actuator")
                || path.startsWith("/health")
                || path.equals("/error")
                || path.startsWith("/favicon")
                || path.startsWith("/static/")
                || path.startsWith("/webjars/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String domain = resolveDomain(request);
        Long tenantId = resolveDomainTenantId(domain);
        if (tenantId != null) {
            TenantContext.set(tenantId);
            SecurityContextHolder.set(TokenConstants.DETAILS_TENANT_ID, tenantId);
            log.debug("[TenantContext] tenantId={}, thread={}", tenantId, Thread.currentThread().getName());
        } else {
            log.debug("[TenantContext] no tenant resolved, host={}, thread={}",
                    domain, Thread.currentThread().getName());
        }
        try {
            // 只跳过 SQL 注入，保留业务归属。显式 callWithTenant 仍可恢复隔离。
            if (ignoreTenantLine(domain)) {
                TenantContext.setIgnore(true);
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            SecurityContextHolder.getLocalMap().remove(TokenConstants.DETAILS_TENANT_ID);
        }
    }

    /**
     * 按规范化后的完整主机名匹配，仅配置可信管理域名，不对供应商域名做后缀匹配。
     */
    private boolean ignoreTenantLine(String domain) {
        return StrUtil.isNotBlank(domain) && tenantInitProperties.getIgnoreDomains().stream()
                .anyMatch(host -> domain.equalsIgnoreCase(StrUtil.trim(host)));
    }

    private Long resolveDomainTenantId(String domain) {
        if (StrUtil.isBlank(domain)) {
            return null;
        }
        // IP 地址默认不查租户表，测试环境走 Nacos IP 映射
        if (InetAddresses.isInetAddress(domain)) {
            return resolveIpTenantId(domain);
        }
        Long cached = tenantDomainCache.getIfPresent(domain);
        if (cached != null) {
            return cached == NOT_TENANT ? null : cached;
        }
        Long tenantId = tenantDomain.resolveClientId(domain);
        tenantDomainCache.put(domain, tenantId == null ? NOT_TENANT : tenantId);
        return tenantId;
    }

    /**
     * 测试环境按 Nacos 配置的 IP -> tenantId 返回租户
     *
     * @param ip 请求 IP
     * @return 租户 ID，未命中或生产环境返回 null
     */
    private Long resolveIpTenantId(String ip) {
        if (SecurityContextHolder.isProd()) {
            return null;
        }
        Long tenantId = tenantInitProperties.getIpTenantMapping().get(ip);
        if (tenantId != null) {
            log.debug("[TenantContext] test ip {} -> tenantId={}", ip, tenantId);
        }
        return tenantId;
    }

    private String resolveDomain(HttpServletRequest request) {
        // 优先自定义 Header，其次 X-Forwarded-Host，最后 Host
        String custom = request.getHeader("X-Platform-Domain");
        if (StrUtil.isNotBlank(custom)) {
            return normalizeHost(custom);
        }
        String forwarded = StrUtil.trim(StrUtil.subBefore(request.getHeader("X-Forwarded-Host"), ',', false));
        return normalizeHost(StrUtil.blankToDefault(forwarded, StrUtil.trim(request.getHeader("Host"))));
    }

    /**
     * 去掉 Host 端口及 IPv6 方括号，避免域名匹配失败
     *
     * @param host 原始 Host
     * @return 规范化后的域名或 IP
     */
    private String normalizeHost(String host) {
        if (StrUtil.isBlank(host)) {
            return host;
        }
        String value = StrUtil.trim(host);
        if (value.startsWith("[")) {
            int end = value.indexOf(']');
            return end > 0 ? value.substring(1, end) : value;
        }
        int firstColon = value.indexOf(':');
        if (firstColon > 0 && firstColon == value.lastIndexOf(':')) {
            return value.substring(0, firstColon);
        }
        return value;
    }
}
