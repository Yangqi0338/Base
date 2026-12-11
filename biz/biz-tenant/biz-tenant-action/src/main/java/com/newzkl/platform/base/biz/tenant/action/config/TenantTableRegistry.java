package com.newzkl.platform.base.biz.tenant.action.config;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.tenant.infrastructure.tenant.TenantTable;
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
    }

    /**
     * 判断表是否属于租户表
     *
     * @param tableName 物理表名
     * @return true=租户表
     */
    public boolean isTenantTable(String tableName) {
        return tenantTables.contains(tableName) || tenantTables.contains("`"+tableName+"`");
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
