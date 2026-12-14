package com.newzkl.platform.base.biz.tenant.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 租户配置
 *
 * <p>统一使用 {@code platform.tenant} 前缀。初始化数据不再维护 SQL 文件，而是从
 * {@code init_*} 表读取；企业相关字段通过 {@link ReplaceRule} 配置替换规则，
 * 测试环境 IP 与租户的映射通过 {@link #ipTenantMapping} 配置，均可放在 Nacos。</p>
 *
 * @author KC
 */
@Configuration
@ConfigurationProperties(prefix = "platform.tenant")
@Data
public class TenantInitProperties {

    /**
     * 初始化配置
     */
    private Init init = new Init();

    /**
     * 测试环境 IP 地址 -> 租户 ID 映射
     *
     * <p>示例：</p>
     * <pre>
     * platform:
     *   tenant:
     *     ip-tenant-mapping:
     *       "192.168.1.10": 123
     *       "::1": 456
     * </pre>
     *
     * <p>仅在非 prod 环境生效，用于本地/测试环境通过 IP 直接访问时指定租户。</p>
     */
    private Map<String, Long> ipTenantMapping = new HashMap<>();

    /**
     * P 管理端免租户 SQL 注入的完整域名列表，默认不豁免。
     * Nacos 示例：{@code platform.tenant.ignore-domains: [admin.example.com]}。
     * 仅填写可信管理入口主机名，不带协议、路径或端口。不要配置供应商注册域名。
     */
    private List<String> ignoreDomains = new ArrayList<>();

    /**
     * 初始化字段替换规则（兼容原有调用）
     *
     * @return 替换规则
     */
    public List<ReplaceRule> getReplaceRules() {
        return init.getReplaceRules();
    }

    /**
     * 设置初始化字段替换规则（兼容原有调用）
     *
     * @param replaceRules 替换规则
     */
    public void setReplaceRules(List<ReplaceRule> replaceRules) {
        init.setReplaceRules(replaceRules);
    }

    /**
     * 初始化配置
     */
    @Data
    public static class Init {

        /**
         * 字段替换规则
         *
         * <p>示例：
         * <pre>
         * platform:
         *   tenant:
         *     init:
         *       replace-rules:
         *         - table: account
         *           column: id
         *           rule: ADMIN_ID
         *         - table: account
         *           column: creator_id
         *           rule: ADMIN_ID
         *         - table: dict
         *           column: value
         *           rule: PAGE_UI_CONFIG
         *           value-type: SQL
         *           condition-column: code
         *           condition-value: "1003"
         * </pre>
         * {@code table} 支持通配符 {@code *}，用于 {@code creator_id}、时间字段等公共列。</p>
         */
        private List<ReplaceRule> replaceRules = new ArrayList<>();
    }

    /**
     * 替换规则
     */
    @Data
    public static class ReplaceRule {

        /**
         * 业务表名，支持 {@code *} 通配
         */
        private String table;

        /**
         * 业务字段名
         */
        private String column;

        /**
         * 规则编码，如 ADMIN_ID、TENANT_ID、TENANT_NAME、ADMIN_PASSWORD、NOW
         */
        private String rule;

        /**
         * 取值类型
         */
        private ValueType valueType = ValueType.AUTO;

        /**
         * 条件字段，可选
         */
        private String conditionColumn;

        /**
         * 条件值，可选
         */
        private String conditionValue;
    }

    /**
     * 替换取值类型
     */
    public enum ValueType {

        /**
         * 按目标字段类型自动转成 SQL 字面量
         */
        AUTO,

        /**
         * 直接作为 SQL 片段写入，调用方负责转义
         */
        SQL,

        /**
         * 写入 NOW()
         */
        NOW,

        /**
         * 写入 NULL
         */
        NULL
    }
}
