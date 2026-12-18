package com.newzkl.platform.base.biz.tenant.action.config;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import org.springframework.stereotype.Component;

/**
 * 默认租户 SQL 处理器
 *
 * <p>对 {@link TenantTableRegistry} 登记的表追加 {@code tenant_id} 条件；
 * 写入时由 MyBatis-Plus 租户插件自动填充租户列。缺少租户上下文时直接拒绝执行，
 * 防止误查或误写全租户数据。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultTenantLineHandler implements TenantLineHandler {

    private final TenantTableRegistry tenantTableRegistry;

    @Override
    public Expression getTenantId() {
        Long tenantId = TenantContext.get();
        if (tenantId == null) {
            throw new IllegalStateException("缺少租户上下文，禁止跨租户访问");
        }
        return new LongValue(tenantId);
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }

    @Override
    public boolean ignoreTable(String tableName) {
        boolean ignore = TenantContext.isIgnore() || !tenantTableRegistry.isTenantTable(tableName);
        if ("supplier".equalsIgnoreCase(tableName)) {
            log.info("[TenantLineHandler] supplier tenantId={}, ignore={}, thread={}",
                    TenantContext.get(), ignore, Thread.currentThread().getName());
        }
        return ignore;
    }
}
