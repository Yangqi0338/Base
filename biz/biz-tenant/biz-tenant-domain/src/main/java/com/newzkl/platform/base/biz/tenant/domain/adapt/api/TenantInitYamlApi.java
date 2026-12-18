package com.newzkl.platform.base.biz.tenant.domain.adapt.api;

/**
 * 分发初始化配置生成接口
 */
public interface TenantInitYamlApi {

    /**
     * 生成带租户接入凭证的分发配置
     *
     * @param appId 租户保存的 OpenAPI 应用 ID
     * @param appSecret 租户保存的 OpenAPI 应用密钥
     * @return YAML 格式的分发配置
     */
    String render(String appId, String appSecret);
}
