package com.newzkl.platform.base.biz.tenant.action.config;

import org.dromara.autotable.core.interceptor.BuildTableMetadataInterceptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 租户 AutoTable 配置
 *
 * <p>租户列补全只在总平台入口生效。
 * 该配置把 {@code @TenantTable} 与租户列名桥接到 AutoTable 建表流程。</p>
 *
 * @author KC
 */
@Configuration
@ConditionalOnClass(name = "org.dromara.autotable.core.interceptor.BuildTableMetadataInterceptor")
public class TenantAutoTableConfig {

    /**
     * 注册租户列补全拦截器
     *
     * @param tenantLineHandler 租户列处理器
     * @return AutoTable 元数据拦截器
     */
    @Bean
    public BuildTableMetadataInterceptor tenantTableMetadataInterceptor(
            DefaultTenantLineHandler tenantLineHandler) {
        return new TenantTableMetadataInterceptor(tenantLineHandler);
    }
}
