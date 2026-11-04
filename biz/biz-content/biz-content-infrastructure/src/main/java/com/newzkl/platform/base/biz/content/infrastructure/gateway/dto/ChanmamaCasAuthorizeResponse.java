package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import lombok.Data;

/**
 * 蝉妈妈 CAS 密码授权响应
 *
 * @author KC
 */
@Data
public class ChanmamaCasAuthorizeResponse {

    /**
     * 业务错误码
     */
    private Integer code;

    /**
     * 业务错误信息
     */
    private String msg;

    /**
     * 请求标识
     */
    private String rid;

    /**
     * 授权数据
     */
    private ChanmamaLoginDataDTO data;
}
