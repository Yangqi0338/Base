package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 蝉妈妈访问凭证换取请求
 *
 * @author KC
 */
@Data
public class ChanmamaAccessTokenReqDTO {

    /**
     * 登录来源
     */
    @JsonProperty("from_platform")
    private String fromPlatform;

    /**
     * 上游应用标识
     */
    private Long appId;

    /**
     * 秒级时间戳
     */
    private Long timeStamp;

    /**
     * CAS 授权凭证
     */
    private String token;

    /**
     * 授权类型
     * @ext CAS 换票固定 cas
     */
    @JsonProperty("grant_type")
    private String grantType;
}
