package com.newzkl.platform.base.biz.user.action.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 租户配置
 *
 * <p>Nacos 根级键 tenant 为嵌套对象(code / imSwitch), 经 {@link Tenant} 绑定后将值镜像到静态字段;
 * 值变更后经 ConfigurationPropertiesRebinder 自动重绑定, 无需重启</p>
 */
@Configuration
@ConfigurationProperties
public class TenantConfig {

    /**
     * 租户 id
     *
     * @ext 对应 Nacos 键 tenant.code, 未配置时为 null
     */
    public static String tenant;

    /**
     * 小程序 IM 开关
     *
     * <p>应付微信审核: 开=小程序展示 IM 功能, 关=前端隐藏 IM 入口</p>
     *
     * @ext 对应 Nacos 键 tenant.imSwitch, 未配置时为 null(视为关闭)
     */
    public static Boolean imSwitch;

    /**
     * Nacos 嵌套对象 tenant 的绑定载体, getter 名必须为 getTenant 才能绑定 tenant.code / tenant.imSwitch
     */
    private final Tenant tenantProps = new Tenant();

    public Tenant getTenant() {
        return tenantProps;
    }

    public static class Tenant {

        public void setCode(String code) {
            TenantConfig.tenant = code;
        }

        public void setImSwitch(Boolean imSwitch) {
            TenantConfig.imSwitch = imSwitch;
        }
    }
}
