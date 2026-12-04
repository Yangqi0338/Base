package com.newzkl.platform.base.common.core.wechat.res;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * code2Session 响应
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class Code2SessionResp extends WxBaseResp {

    /**
     * 用户 openid
     */
    private String openid;

    /**
     * 用户 unionid（未绑定开放平台时缺失）
     */
    private String unionid;
}
