package com.newzkl.platform.base.biz.finance.model.xpay;

import lombok.Data;

/**
 * 微信小程序 jscode2session 结果 (虚拟支付)
 *
 * <p>{@code sessionKey} 用于用户态签名, 用后即弃, 不落库不缓存</p>
 *
 * @author noah
 */
@Data
public class XpaySessionDTO {

    /**
     * 小程序用户 openId
     */
    private String openId;

    /**
     * 会话密钥 session_key
     *
     * @ext 仅用于本次下单的用户态签名 signature 计算
     */
    private String sessionKey;
}
