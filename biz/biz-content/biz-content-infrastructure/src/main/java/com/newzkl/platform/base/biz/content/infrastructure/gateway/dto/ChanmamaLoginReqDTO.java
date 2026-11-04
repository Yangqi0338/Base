package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 蝉妈妈静默登录请求
 *
 * @author KC
 */
@Data
public class ChanmamaLoginReqDTO {

    /**
     * 上游应用标识
     */
    private Long appId;

    /**
     * 秒级时间戳
     */
    private Long timeStamp;

    /**
     * 登录来源
     * @ext 上游字段名为 from_platform
     */
    @JsonProperty("from_platform")
    private String fromPlatform;

    /**
     * 登录手机号
     */
    private String username;

    /**
     * 登录密码
     * @ext 提交前已做 MD5
     */
    private String password;
}
