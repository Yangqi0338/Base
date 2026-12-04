package com.newzkl.platform.base.common.core.wechat.req;

/**
 * getuserphonenumber 请求体
 *
 * @param code 手机号授权凭证
 * @author KC
 */
public record PhoneReq(String code) {
}
