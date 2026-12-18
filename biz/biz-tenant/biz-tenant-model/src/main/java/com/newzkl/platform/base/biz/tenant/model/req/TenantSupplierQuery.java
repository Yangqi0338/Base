package com.newzkl.platform.base.biz.tenant.model.req;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户供应商列表查询条件
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TenantSupplierQuery extends BizPageQuery {

    /**
     * 租户 ID
     */
    @NotNull(message = "租户ID不能为空")
    private Long tenantId;

    /**
     * 供应商名称
     */
    private String name;
}
