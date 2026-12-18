package com.newzkl.platform.base.biz.tenant.action.config;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.tenant.infrastructure.tenant.TenantTable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 租户表注册表
 *
 * <p>扫描 {@code @TenantTable} 标注的 DO，收集其物理表名。
 * 扫描包可通过 {@code platform.tenant.table-scan-packages} 配置，多个包用逗号分隔。</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class TenantTableRegistry {

    private final Set<String> tenantTables;

    public TenantTableRegistry(
            @Value("${platform.tenant.table-scan-packages:com.newzkl.platform}") String scanPackages) {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(TenantTable.class));
        this.tenantTables = Arrays.stream(scanPackages.split(","))
                .map(String::trim)
                .filter(packageName -> !packageName.isEmpty())
                .flatMap(packageName -> scanner.findCandidateComponents(packageName).stream())
                .map(BeanDefinition::getBeanClassName)
                .filter(Objects::nonNull)
                .map(this::tableName)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
        log.info("[TenantTableRegistry] registered tenant tables: {}", this.tenantTables);
    }

    /**
     * 判断表是否属于租户表
     *
     * @param tableName 物理表名
     * @return true=租户表
     */
    public boolean isTenantTable(String tableName) {
        return tenantTables.contains(normalizeTableName(tableName));
    }

    /**
     * 规范化 SQL 中的表名
     *
     * <p>MyBatis-Plus 租户插件传入的表名可能带引号（如 {@code 'supplier'}、
     * {@code `supplier`}）或 schema 前缀，统一去掉后再匹配注册表。</p>
     *
     * @param tableName 原始表名
     * @return 规范化后的表名
     */
    private String normalizeTableName(String tableName) {
        if (tableName == null) {
            return null;
        }
        String normalized = stripQuotes(tableName.trim());
        int dot = normalized.lastIndexOf('.');
        if (dot >= 0 && dot < normalized.length() - 1) {
            normalized = stripQuotes(normalized.substring(dot + 1).trim());
        }
        return normalized;
    }

    /**
     * 去掉表名两端的单引号、反引号或双引号
     *
     * @param value 表名
     * @return 去引号后的表名
     */
    private String stripQuotes(String value) {
        if (value == null || value.length() < 2) {
            return value;
        }
        char first = value.charAt(0);
        char last = value.charAt(value.length() - 1);
        if ((first == '\'' || first == '`' || first == '"') && first == last) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    /**
     * 读取 DO 上的物理表名
     *
     * @param className DO 类名
     * @return 表名，未标注 {@link TableName} 返回 null
     */
    private String tableName(String className) {
        try {
            Class<?> clazz = Class.forName(className);
            TableName tableName = clazz.getAnnotation(TableName.class);
            return tableName == null ? null : tableName.value();
        } catch (ClassNotFoundException e) {
            return null;
        }
    }
}
