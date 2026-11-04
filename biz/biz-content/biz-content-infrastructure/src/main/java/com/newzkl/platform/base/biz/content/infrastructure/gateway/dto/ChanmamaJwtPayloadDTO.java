package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import lombok.Data;

/**
 * 蝉妈妈登录凭证载荷
 *
 * @author KC
 */
@Data
public class ChanmamaJwtPayloadDTO {

    /**
     * 过期时间
     * @ext 秒级时间戳
     */
    private Long exp;
}
