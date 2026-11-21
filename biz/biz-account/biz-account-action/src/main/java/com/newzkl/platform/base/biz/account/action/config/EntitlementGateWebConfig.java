package com.newzkl.platform.base.biz.account.action.config;

import com.newzkl.platform.base.biz.account.action.interceptor.SupplierEntitlementInterceptor;
import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 供应商权益门禁注册
 *
 * <p>拦截器在安全上下文过滤器之后、controller 之前执行, 覆盖全部请求路径</p>
 *
 * @author KC
 */
@Configuration
@RequiredArgsConstructor
public class EntitlementGateWebConfig implements WebMvcConfigurer {

    private final AccountEntitlementDomain accountEntitlementDomain;

    private final LevelDomain levelDomain;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SupplierEntitlementInterceptor(accountEntitlementDomain, levelDomain))
                .addPathPatterns("/**");
    }
}
