package com.newzkl.platform.base.biz.user.model.tenant.res;

import lombok.Data;

/**
 * 用户所属租户出参
 */
@Data
public class UserTenantRes {

    /**
     * 租户 id
     *
     * @ext 取值来自 Nacos 配置 tenant
     */
    private String tenant;
}
