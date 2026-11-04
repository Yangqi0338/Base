package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 蝉妈妈 CAS 密码授权请求
 *
 * @author KC
 */
@Data
public class ChanmamaCasAuthorizeReqDTO {

    /**
     * 上游应用标识
     */
    @JsonProperty("appid")
    private Long appId;

    /**
     * 授权类型
     * @ext 验证码登录固定 code
     */
    @JsonProperty("grant_type")
    private String grantType;

    /**
     * 登录手机号
     */
    private String mobile;

    /**
     * 短信验证码
     */
    private String code;

    /**
     * 登录设备
     * @ext 网页端固定 PC
     */
    private String device;
}
