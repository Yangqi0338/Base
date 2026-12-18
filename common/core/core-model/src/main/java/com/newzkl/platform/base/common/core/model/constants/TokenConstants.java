package com.newzkl.platform.base.common.core.model.constants;

/**
 * 令牌与请求头透传字段常量
 *
 * @author muc_fang
 */
public interface TokenConstants {
    /**
     * 请求头标识
     */
    String AUTHENTICATION = "token";
    /**
     * 令牌前缀
     */
    String PREFIX = "Bearer ";
    /**
     * 令牌秘钥
     */
    String SECRET = "abcdefghijklmnopqrstuvwxyz";

    /**
     * TOKEN: 客户端字段
     */
    String FACADE = "FACADE";

    /**
     * TOKEN: 客户端字段
     */
    String REQUEST_CLIENT = "client";
    /**
     * TOKEN: 客户端字段
     */
    String DETAILS_CLIENT = "clientList";
    /**
     * 请求头标识
     */
    String DETAILS_IDENTITY = "identityList";
    /**
     * TOKEN: 用户ID字段
     */
    String DETAILS_ACCOUNT_ID = "account_id";
    /**
     * TOKEN: 用户名字段
     */
    String DETAILS_USERNAME = "username";
    /**
     * TOKEN: 登录账号信息
     */
    String DETAILS_INFO = "loginInfo";
    /**
     * TOKEN: 企业角色字段
     */
    String DETAILS_COMPANY_ROLE = "companyRole";
    /**
     * TOKEN: 上级ID
     */
    String DETAILS_UP_ID = "up_id";
    /**
     * TOKEN: 租户 ID
     */
    String DETAILS_TENANT_ID = "tenant_id";

    /**
     * 请求头: 租户 ID，内部 facade 远程调用时透传
     */
    String TENANT_ID_HEADER = "X-Tenant-Id";

    /**
     * 请求头: 内部 facade 调用标记
     */
    String FACADE_HEADER = "X-Facade";

    /**
     * 访问信息 (IP) RequestInfo.class
     */
    String REQUEST_INFO = "request_info";
}
