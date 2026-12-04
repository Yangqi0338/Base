package com.newzkl.platform.base.common.core.wechat;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;

/**
 * 微信小程序枚举集合
 *
 * @author KC
 */
public class WxEnum implements Serializable {

    // ─── OAuth grant_type ─────────────────────────────────────────────────────

    /**
     * 微信 OAuth grant_type
     */
    @Getter
    @AllArgsConstructor
    public enum GrantType {

        /**
         * stable_token: 客户端凭证授权
         */
        CLIENT_CREDENTIAL("client_credential"),

        /**
         * jscode2session: 授权码换会话
         */
        AUTHORIZATION_CODE("authorization_code");

        private final String code;
    }
}
