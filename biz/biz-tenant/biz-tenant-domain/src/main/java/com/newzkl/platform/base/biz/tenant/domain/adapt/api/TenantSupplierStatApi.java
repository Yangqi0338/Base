package com.newzkl.platform.base.biz.tenant.domain.adapt.api;

import com.newzkl.platform.base.biz.tenant.model.dto.TenantSupplierStatDTO;
import com.newzkl.platform.base.biz.tenant.model.req.TenantSupplierStatQuery;

import java.util.List;
import java.util.Map;

/**
 * 租户供应商统计出站端口
 *
 * <p>租户域只定义查询口子，具体统计逻辑由部署侧插件实现。</p>
 *
 * @author KC
 */
public interface TenantSupplierStatApi {

    /**
     * 批量查询租户供应商统计
     *
     * @param queries 租户统计目标（租户 ID + 渠道账号 ID）
     * @return 租户 ID 到统计指标的映射
     */
    Map<Long, TenantSupplierStatDTO> summaryByTenants(List<TenantSupplierStatQuery> queries);
}
