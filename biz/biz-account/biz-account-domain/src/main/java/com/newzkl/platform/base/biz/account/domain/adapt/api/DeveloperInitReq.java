package com.newzkl.platform.base.biz.account.domain.adapt.api;

import lombok.Data;

import java.io.Serializable;

/**
 * 开放平台开发者初始化入参
 *
 * @author KC
 */
@Data
public class DeveloperInitReq implements Serializable {

    /**
     * 账户ID
     */
    private Long accountId;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 应用ID
     */
    private String appId;

    /**
     * 应用密钥
     */
    private String secret;
}
