package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Facade 分页查询基类
 *
 * <p>仅承载 facade 层通用分页字段。租户范围由 {@code TenantContext} 控制，
 * 不在查询模型中显式传递 tenantId。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FacadePageQuery extends BizPageQuery {
}
