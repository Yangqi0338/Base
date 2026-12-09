package com.newzkl.platform.base.biz.tenant.model.req;

import lombok.Data;

/**
 * 租户列表查询条件
 *
 * @author KC
 */
@Data
public class TenantQuery {

    /**
     * 名称关键词 (模糊搜索)
     */
    private String name;

    /**
     * 租户编码
     */
    private String code;

    /**
     * 页码
     */
    private Integer pageNum = 1;

    /**
     * 每页条数
     */
    private Integer pageSize = 20;
}
