package com.newzkl.platform.base.common.core.wechat.req;

/**
 * stable_token 请求体（grant_type/appid/secret/force_refresh 为微信原始字段名）
 *
 * @param grant_type    授权类型: client_credential
 * @param appid         小程序 AppID
 * @param secret        小程序 AppSecret
 * @param force_refresh 是否强刷
 * @author KC
 */
public record StableTokenReq(String grant_type, String appid, String secret, boolean force_refresh) {
}
