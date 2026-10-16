package com.newzkl.platform.base.biz.user.action.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 租户配置
 *
 * <p>租户 id 由 Nacos 集中下发, 值变更后经 ConfigurationPropertiesRebinder 自动重绑定, 无需重启</p>
 */
@Configuration
@ConfigurationProperties
public class TenantConfig {

    /**
     * 租户 id
     *
     * @ext 对应 Nacos 根级键 tenant, 未配置时为 null
     */
    public static String tenant;

    public void setTenant(String tenant) {
        TenantConfig.tenant = tenant;
    }
}
