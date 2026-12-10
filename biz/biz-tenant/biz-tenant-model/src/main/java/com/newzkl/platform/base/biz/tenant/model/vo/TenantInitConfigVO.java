package com.newzkl.platform.base.biz.tenant.model.vo;

import lombok.Data;

/**
 * 租户初始化信息及部署包下载地址
 *
 * @author KC
 */
@Data
public class TenantInitConfigVO {

    /**
     * 租户 ID
     */
    private Long tenantId;

    /**
     * 租户名称
     */
    private String tenantName;

    /**
     * 分发初始化部署包下载地址
     */
    private String downloadUrl;

    /**
     * 渠道平台 openapi 接入地址 (总平台域名 + 路径前缀)
     */
    private String openapiBaseUrl;
}
