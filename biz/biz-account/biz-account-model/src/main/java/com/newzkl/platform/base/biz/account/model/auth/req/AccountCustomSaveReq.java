package com.newzkl.platform.base.biz.account.model.auth.req;

import lombok.Data;

/**
 * 身份自行注册请求参数
 *
 * @author muc_fang
 * @date 2024/2/22 11:22
 */
@Data
public class AccountCustomSaveReq extends AccountSaveReq {

    /**
     * 代理注册默认验证码
     *
     * <p>语义为"平台代理注册免验证码"。</p>
     */
    private static final String PROXY_REGISTER_CODE = "147852";

    /**
     * 构建代理注册用的账号注册参数
     *
     * @param username 登录凭证 (手机号或账号)
     * @return 账号注册参数
     * @author KC
     */
    public static AccountCustomSaveReq proxyRegister(String username) {
        AccountCustomSaveReq req = new AccountCustomSaveReq();
        req.setUsername(username);
        req.setCode(PROXY_REGISTER_CODE);
        return req;
    }
}
