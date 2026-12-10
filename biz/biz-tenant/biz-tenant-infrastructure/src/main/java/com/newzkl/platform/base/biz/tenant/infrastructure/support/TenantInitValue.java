package com.newzkl.platform.base.biz.tenant.infrastructure.support;

/**
 * 租户初始化替换取值
 *
 * <p>Nacos 中的 {@code rule} 必须使用本枚举的编码，避免规则名写错后静默失效。</p>
 *
 * @author KC
 */
public enum TenantInitValue {

    /**
     * 新分配的租户 ID
     */
    TENANT_ID,

    /**
     * 租户名称
     */
    TENANT_NAME,

    /**
     * 租户编码
     */
    TENANT_CODE,

    /**
     * 租户请求域名
     */
    TENANT_DOMAIN,

    /**
     * 新分配的管理员 ID
     */
    ADMIN_ID,

    /**
     * 管理员登录名
     */
    ADMIN_USERNAME,

    /**
     * 管理员初始密码（BCrypt）
     */
    ADMIN_PASSWORD,

    /**
     * 总账钱包 ID
     */
    PURSE_TOTAL_ID,

    /**
     * 采购金钱包 ID
     */
    PURSE_PURCHASE_ID,

    /**
     * 管理员账号-角色关系 ID
     */
    ADMIN_ROLE_RELATION_ID,

    /**
     * 总平台页面配置 JSON，SQL 片段
     */
    PAGE_UI_CONFIG,

    /**
     * 数字 0
     */
    ZERO,

    /**
     * 写入 NOW()
     */
    NOW,

    /**
     * 写入 NULL
     */
    NULL
}
