package com.newzkl.platform.base.biz.finance.domain.xpay;

import cn.hutool.crypto.SecureUtil;

import java.nio.charset.StandardCharsets;

/**
 * 微信虚拟支付签名工具
 *
 * <p>paySig/signature 均为 hmac_sha256 转 hex 小写:</p>
 * <ul>
 * <li>支付签名 paySig = hmac_sha256(appKey, uri + '&amp;' + 报文), 前端 wx.requestVirtualPayment 的 uri 固定为
 * {@code requestVirtualPayment}, 服务端 API 为接口路径 (如 {@code /xpay/query_order}), 不带 query string</li>
 * <li>用户态签名 signature = hmac_sha256(sessionKey, 报文)</li>
 * </ul>
 *
 * @author noah
 */
public final class XpaySigner {

    private XpaySigner() {
    }

    /**
     * 计算支付签名 paySig
     *
     * @param appKey 对应环境的 AppKey (env=0 现网, env=1 沙箱)
     * @param uri    签名 uri, 不带 query string
     * @param body   参与签名的报文, 须与实际请求/传给前端的报文完全一致
     * @return hex 小写签名
     */
    public static String paySig(String appKey, String uri, String body) {
        return hmac(appKey, uri + "&" + body);
    }

    /**
     * 计算用户态签名 signature
     *
     * @param sessionKey 用户当前有效 session_key
     * @param body       参与签名的报文, 须与实际请求/传给前端的报文完全一致
     * @return hex 小写签名
     */
    public static String signature(String sessionKey, String body) {
        return hmac(sessionKey, body);
    }

    /**
     * hmac_sha256 后转 hex 小写
     *
     * @param key 密钥
     * @param msg 报文
     * @return hex 小写签名
     */
    private static String hmac(String key, String msg) {
        return SecureUtil.hmacSha256(key.getBytes(StandardCharsets.UTF_8)).digestHex(msg);
    }
}
