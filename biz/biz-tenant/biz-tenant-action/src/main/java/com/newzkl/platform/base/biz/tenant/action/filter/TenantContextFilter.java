package com.newzkl.platform.base.biz.tenant.action.filter;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.tenant.domain.TenantDomain;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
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

    private final TenantDomain tenantDomain;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Long tenantId = resolveDomainTenantId(request);
        if (tenantId != null) {
            TenantContext.set(tenantId);
            SecurityContextHolder.set(TokenConstants.DETAILS_TENANT_ID, tenantId);
            log.debug("[TenantContext] tenantId={}", tenantId);
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            SecurityContextHolder.getLocalMap().remove(TokenConstants.DETAILS_TENANT_ID);
        }
    }

    private Long resolveDomainTenantId(HttpServletRequest request) {
        String domain = resolveDomain(request);
        if (StrUtil.isBlank(domain)) {
            return null;
        }
        return tenantDomain.resolveClientId(domain);
    }

    private String resolveDomain(HttpServletRequest request) {
        // 优先自定义 Header，其次 X-Forwarded-Host，最后 Host
        String custom = request.getHeader("X-Platform-Domain");
        if (StrUtil.isNotBlank(custom)) {
            return StrUtil.trim(custom);
        }
        String forwarded = StrUtil.trim(StrUtil.subBefore(request.getHeader("X-Forwarded-Host"), ',', false));
        return StrUtil.blankToDefault(forwarded, StrUtil.trim(request.getHeader("Host")));
    }
}
