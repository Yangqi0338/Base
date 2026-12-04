package com.newzkl.platform.base.common.core.wechat.req;

/**
 * code2Session GET form 参数 bean（appid/secret/jsCode/grantType 经 camelCase→snake_case 转换）
 *
 * @param appid     小程序 AppID
 * @param secret    小程序 AppSecret
 * @param jsCode    微信登录临时凭证
 * @param grantType 授权类型: authorization_code
 * @author KC
 */
public record Code2SessionReq(String appid, String secret, String jsCode, String grantType) {
}
