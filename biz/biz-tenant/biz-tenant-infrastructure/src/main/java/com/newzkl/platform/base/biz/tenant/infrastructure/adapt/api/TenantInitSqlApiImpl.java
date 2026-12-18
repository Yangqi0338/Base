package com.newzkl.platform.base.biz.tenant.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantInitSqlApi;
import com.newzkl.platform.base.biz.tenant.infrastructure.support.TenantInitSqlExporter;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 租户初始化 SQL 出站端口实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class TenantInitSqlApiImpl implements TenantInitSqlApi {

    private final TenantInitSqlExporter tenantInitSqlExporter;

    @Override
    public String export(TenantDTO tenant) {
        return tenantInitSqlExporter.export(tenant);
    }
}
