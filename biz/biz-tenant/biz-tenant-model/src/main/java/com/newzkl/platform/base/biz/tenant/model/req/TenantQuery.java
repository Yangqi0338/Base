package com.newzkl.platform.base.biz.tenant.model.req;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户列表查询条件
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class TenantQuery extends BizPageQuery {

    /**
     * 名称关键词 (模糊搜索)
     */
    private String name;

    /**
     * 租户编码
     */
    private String code;
}
