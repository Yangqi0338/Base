package com.newzkl.platform.base.common.core.wechat.res;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * stable_token 响应
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class StableTokenResp extends WxBaseResp {

    /**
     * access_token
     */
    private String access_token;

    /**
     * 有效期（秒）
     */
    private Long expires_in;
}
