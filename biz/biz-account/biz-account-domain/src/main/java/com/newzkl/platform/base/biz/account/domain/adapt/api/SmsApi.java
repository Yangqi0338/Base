package com.newzkl.platform.base.biz.account.domain.adapt.api;

/**
 * 短信端口
 */
public interface SmsApi {

    /**
     * 注销账号
     *
     * @param username 账户
     * @param code  验证码
     */
    void destroyUser(String username, String code);

    /**
     * 注销im
     *
     * @param phone 手机号
     * @param code  验证码
     */
    void imDel(String phone, String code);
}