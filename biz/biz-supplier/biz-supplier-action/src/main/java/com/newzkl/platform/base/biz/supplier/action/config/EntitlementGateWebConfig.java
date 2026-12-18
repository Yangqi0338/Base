package com.newzkl.platform.base.biz.supplier.action.config;

import com.newzkl.platform.base.biz.account.facade.AccountEntitlementFacade;
import com.newzkl.platform.base.biz.supplier.action.interceptor.SupplierEntitlementInterceptor;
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

    private final AccountEntitlementFacade accountEntitlementFacade;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SupplierEntitlementInterceptor(accountEntitlementFacade))
                .addPathPatterns("/**");
    }
}
