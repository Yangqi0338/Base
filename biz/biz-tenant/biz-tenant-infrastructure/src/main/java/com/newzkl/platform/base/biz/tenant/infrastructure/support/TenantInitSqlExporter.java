package com.newzkl.platform.base.biz.tenant.infrastructure.support;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Map;

/**
 * 分发初始化 SQL 导出器
 *
 * <p>表结构由 AutoTable 在建库时生成；本类只负责从 {@code init_*} 表导出初始化数据。
 * 企业相关字段通过 {@link TenantInitSeedSqlBuilder} 的替换规则生成。</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class TenantInitSqlExporter {

    private static final String ADMIN_USERNAME = "admin";

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private static final HexFormat HEX = HexFormat.of();

    private final TenantInitSeedSqlBuilder tenantInitSeedSqlBuilder;

    /**
     * 生成新分发的初始化数据 SQL
     *
     * @param tenant 总平台租户档案
     * @return 新分发库的初始化数据脚本，文件头包含首次登录凭证
     */
    public String export(TenantDTO tenant) {
        ThrowsException.isTrue(StrUtil.hasBlank(tenant.getName(), tenant.getCode(), tenant.getRequestDomain()),
                BaseErrorCode.PARAM, "租户名称、编码和请求域名均为必填项");
        ThrowsException.isNull(tenant.getId(), BaseErrorCode.PARAM, "租户 ID 不能为空");

        byte[] passwordBytes = new byte[18];
        RANDOM.nextBytes(passwordBytes);
        String initialPassword = Base64.getUrlEncoder().withoutPadding().encodeToString(passwordBytes);

        String seedSql = tenantInitSeedSqlBuilder.build(replacementValues(tenant, initialPassword));
        return """
                -- SCM 首次登录账号 %s
                -- SCM 首次登录密码 %s
                SET NAMES utf8mb4;

                START TRANSACTION;
                %s
                COMMIT;
                """.formatted(ADMIN_USERNAME, initialPassword, seedSql);
    }

    private Map<TenantInitValue, String> replacementValues(TenantDTO tenant, String initialPassword) {
        Map<TenantInitValue, String> values = new EnumMap<>(TenantInitValue.class);
        values.put(TenantInitValue.TENANT_ID, String.valueOf(tenant.getId()));
        values.put(TenantInitValue.TENANT_NAME, tenant.getName());
        values.put(TenantInitValue.TENANT_CODE, tenant.getCode());
        values.put(TenantInitValue.TENANT_DOMAIN, tenant.getRequestDomain());
        values.put(TenantInitValue.ADMIN_ID, String.valueOf(IdWorker.getId()));
        values.put(TenantInitValue.ADMIN_USERNAME, ADMIN_USERNAME);
        values.put(TenantInitValue.ADMIN_PASSWORD, PASSWORD_ENCODER.encode(initialPassword));
        values.put(TenantInitValue.PURSE_TOTAL_ID, String.valueOf(IdWorker.getId()));
        values.put(TenantInitValue.PURSE_PURCHASE_ID, String.valueOf(IdWorker.getId()));
        values.put(TenantInitValue.ADMIN_ROLE_RELATION_ID, String.valueOf(IdWorker.getId()));
        values.put(TenantInitValue.PAGE_UI_CONFIG,
                "JSON_OBJECT('name', " + sqlText(tenant.getName()) + ", 'path', '')");
        values.put(TenantInitValue.ZERO, "0");
        return values;
    }

    private static String sqlText(String value) {
        return "CONVERT(X'" + HEX.formatHex(value.getBytes(StandardCharsets.UTF_8)) + "' USING utf8mb4)";
    }
}
