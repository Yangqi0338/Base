package com.newzkl.platform.base.biz.tenant.domain.adapt.api;

import com.newzkl.platform.base.biz.tenant.model.dto.TenantDTO;

/**
 * 租户初始化 SQL 出站端口
 *
 * @author KC
 */
public interface TenantInitSqlApi {

    /**
     * 生成租户初始化 SQL
     *
     * @param tenant 租户 DTO
     * @return 初始化 SQL
     */
    String export(TenantDTO tenant);
}
