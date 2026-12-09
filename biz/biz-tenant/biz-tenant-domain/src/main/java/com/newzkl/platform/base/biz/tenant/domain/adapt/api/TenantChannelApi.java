package com.newzkl.platform.base.biz.tenant.domain.adapt.api;

import com.newzkl.platform.base.biz.tenant.model.dto.TenantChannelDTO;

/**
 * 总平台租户渠道开户接口
 */
public interface TenantChannelApi {

    /**
     * 开通租户渠道账号并获取其开发者凭证
     *
     * @param tenantId 租户 ID
     * @param phone 登录手机号
     * @param name 租户名称
     * @return 渠道账号和开发者接入信息
     */
    TenantChannelDTO create(Long tenantId, String phone, String name);
}
