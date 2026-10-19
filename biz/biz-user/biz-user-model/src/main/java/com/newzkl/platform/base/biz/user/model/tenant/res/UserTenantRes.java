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

    /**
     * 小程序 IM 开关
     *
     * @ext 取值来自 Nacos 配置 tenant.imSwitch, 未配置时为 false; 关=前端隐藏 IM 功能
     */
    private Boolean imSwitch;
}
