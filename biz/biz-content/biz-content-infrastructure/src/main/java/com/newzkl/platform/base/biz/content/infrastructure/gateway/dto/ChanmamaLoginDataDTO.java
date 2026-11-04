package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Data;

/**
 * 蝉妈妈登录数据
 *
 * @author KC
 */
@Data
@JsonDeserialize(using = ChanmamaLoginDataDeserializer.class)
public class ChanmamaLoginDataDTO {

    /**
     * 登录凭证
     */
    private String token;

    /**
     * 访问凭证
     * @ext 上游兼容字段
     */
    private String accessToken;

    /**
     * 授权凭证
     * @ext 上游兼容字段
     */
    private String authorization;
}
