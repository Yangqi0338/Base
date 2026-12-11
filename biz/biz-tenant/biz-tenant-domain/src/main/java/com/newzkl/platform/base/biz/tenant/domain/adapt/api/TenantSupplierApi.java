package com.newzkl.platform.base.biz.tenant.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.tenant.model.req.TenantSupplierQuery;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantSupplierVO;

import java.util.List;
import java.util.Map;

/**
 * 租户供应商出站端口
 *
 * <p>租户域只依赖本接口读取供应商列表和数量，具体实现由部署侧插件提供。</p>
 *
 * @author KC
 */
public interface TenantSupplierApi {

    /**
     * 分页查询租户下供应商
     *
     * @param tenantId 租户 ID
     * @param query    查询条件
     * @return 供应商分页
     */
    Page<TenantSupplierVO> page(Long tenantId, TenantSupplierQuery query);

    /**
     * 批量统计租户供应商数量
     *
     * @param tenantIds 租户 ID 集合
     * @return 租户 ID 到供应商数量的映射
     */
    Map<Long, Long> countByTenantIds(List<Long> tenantIds);
}
