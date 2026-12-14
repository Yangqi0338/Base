package com.newzkl.platform.base.biz.tenant.model.req;

import lombok.Data;

/**
 * 租户统计目标
 *
 * <p>租户 ID 用于 SPU、供应商归属；渠道账号 ID 用于订单归属。</p>
 *
 * @author KC
 */
@Data
public class TenantSupplierStatQuery {

    /**
     * 租户 ID
     */
    private Long tenantId;

    /**
     * 租户渠道账号 ID
     */
    private Long channelId;
}
