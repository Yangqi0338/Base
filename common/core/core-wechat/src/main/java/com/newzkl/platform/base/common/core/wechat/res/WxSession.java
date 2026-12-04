package com.newzkl.platform.base.common.core.wechat.res;

/**
 * 微信小程序 code2session 返回会话
 *
 * @param openId  用户 openid
 * @param unionId 用户 unionid（未关联公众号时为 null）
 * @author KC
 */
public record WxSession(String openId, String unionId) {
}
