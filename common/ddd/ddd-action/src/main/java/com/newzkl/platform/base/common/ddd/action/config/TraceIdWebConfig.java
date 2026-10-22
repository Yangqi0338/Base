package com.newzkl.platform.base.common.ddd.action.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * traceId 过滤器注册
 *
 * <p>置于最高优先级, 保证安全上下文与业务日志都能拿到 traceId。</p>
 *
 * @author KC
 */
@Configuration
public class TraceIdWebConfig {

    /**
     * 注册 traceId 过滤器
     *
     * @return 过滤器注册 bean
     */
    @Bean
    public FilterRegistrationBean<TraceIdFilter> traceIdFilterRegistration() {
        FilterRegistrationBean<TraceIdFilter> registration = new FilterRegistrationBean<>(new TraceIdFilter());
        registration.addUrlPatterns("/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
