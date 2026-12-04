package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.XpayApi;
import com.newzkl.platform.base.biz.finance.domain.xpay.XpaySigner;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayOrderDTO;
import com.newzkl.platform.base.biz.finance.model.xpay.XpaySessionDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.HuiFuProperties;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.XpayProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 微信虚拟支付出站端口实现
 *
 * <p>jscode2session 与 stable_token 直调微信 HTTP (hutool), 小程序凭证沿用
 * {@code platform.fi.huifu} 的 wx-app-id / wx-app-secret;
 * query_order 需 access_token + pay_sig (挂 query string)</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class XpayApiImpl implements XpayApi {

    private static final String CODE2SESSION_URL = "https://api.weixin.qq.com/sns/jscode2session";
    private static final String STABLE_TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/stable_token";
    private static final String QUERY_ORDER_URI = "/xpay/query_order";
    private static final String QUERY_ORDER_URL = "https://api.weixin.qq.com" + QUERY_ORDER_URI;
    private static final int ERRCODE_INVALID_TOKEN = 40001;

    @Override
    public XpaySessionDTO session(String jsCode) {
        ThrowsException.isBlank(jsCode, "微信登录凭证不能为空");
        try (HttpResponse response = HttpRequest.get(CODE2SESSION_URL)
                .form("appid", HuiFuProperties.wxAppId)
                .form("secret", HuiFuProperties.wxAppSecret)
                .form("js_code", jsCode)
                .form("grant_type", "authorization_code")
                .timeout(10_000)
                .execute()) {
            JSONObject json = JSONUtil.parseObj(response.body());
            Integer errcode = json.getInt("errcode");
            if (errcode != null && errcode != 0) {
                log.error("虚拟支付 jscode2session 失败 errcode={}, errmsg={}", errcode, json.getStr("errmsg"));
                ThrowsException.exception(BaseErrorCode.REMOTE, "微信授权失败: " + json.getStr("errmsg"));
            }
            String openId = json.getStr("openid");
            ThrowsException.isTrue(StrUtil.isBlank(openId), BaseErrorCode.REMOTE, "微信授权失败: openId 为空");
            XpaySessionDTO dto = new XpaySessionDTO();
            dto.setOpenId(openId);
            dto.setSessionKey(json.getStr("session_key"));
            return dto;
        }
    }

    @Override
    public XpayOrderDTO queryOrder(String openId, int env, String outTradeNo) {
        // 报文先定串再签名, 签名串与实际请求体必须完全一致
        String body = JSONUtil.createObj()
                .set("openid", openId)
                .set("env", env)
                .set("order_id", outTradeNo)
                .toString();
        return queryOrder(body, outTradeNo, false);
    }

    /**
     * 反查虚拟支付订单, token 失效 (40001) 时强刷一次重试
     *
     * @param body           请求报文串
     * @param outTradeNo     业务订单号 (日志用)
     * @param tokenRefreshed 是否已强刷过 token
     * @return 订单信息, 查无返回 null
     */
    private XpayOrderDTO queryOrder(String body, String outTradeNo, boolean tokenRefreshed) {
        String appKey = XpayProperties.env != null && XpayProperties.env == 1
                ? XpayProperties.sandboxAppKey : XpayProperties.appKey;
        String url = QUERY_ORDER_URL + "?access_token=" + accessToken(tokenRefreshed)
                + "&pay_sig=" + XpaySigner.paySig(appKey, QUERY_ORDER_URI, body);
        try (HttpResponse response = HttpRequest.post(url)
                .body(body)
                .timeout(10_000)
                .execute()) {
            JSONObject json = JSONUtil.parseObj(response.body());
            int errcode = json.getInt("errcode", 0);
            if (errcode == ERRCODE_INVALID_TOKEN && !tokenRefreshed) {
                accessToken(true);
                return queryOrder(body, outTradeNo, true);
            }
            if (errcode != 0) {
                log.error("虚拟支付 query_order 失败 outTradeNo={}, errcode={}, errmsg={}",
                        outTradeNo, errcode, json.getStr("errmsg"));
                ThrowsException.exception(BaseErrorCode.REMOTE, "虚拟支付订单反查失败: " + json.getStr("errmsg"));
            }
            JSONObject order = json.getJSONObject("order");
            if (order == null) {
                return null;
            }
            XpayOrderDTO dto = new XpayOrderDTO();
            dto.setOrderId(order.getStr("order_id"));
            dto.setStatus(order.getInt("status"));
            dto.setPaidFee(order.getLong("paid_fee"));
            dto.setEnvType(order.getInt("env_type"));
            return dto;
        }
    }

    /**
     * 取 access_token (缓存优先, stable_token 接口)
     *
     * @param forceRefresh true 跳过缓存强制刷新
     * @return access_token
     */
    private String accessToken(boolean forceRefresh) {
        String cacheKey = RedisEnum.Key.WX_AUTH_ACCESS_TOKEN.getCode();
        if (!forceRefresh) {
            String cached = RedisUtil.get(cacheKey);
            if (StrUtil.isNotBlank(cached)) {
                return cached;
            }
        }
        try (HttpResponse response = HttpRequest.post(STABLE_TOKEN_URL)
                .body(JSONUtil.toJsonStr(new StableTokenReq(
                        "client_credential", HuiFuProperties.wxAppId, HuiFuProperties.wxAppSecret, forceRefresh)))
                .timeout(10_000)
                .execute()) {
            JSONObject json = JSONUtil.parseObj(response.body());
            int errcode = json.getInt("errcode", 0);
            if (errcode != 0) {
                log.error("stable_token 获取失败 errcode={}, errmsg={}", errcode, json.getStr("errmsg"));
                ThrowsException.exception(BaseErrorCode.REMOTE, "微信凭证获取失败: " + json.getStr("errmsg"));
            }
            String token = json.getStr("access_token");
            long expiresIn = json.getLong("expires_in", 7200L);
            RedisUtil.set(cacheKey, token, Math.max(expiresIn - 300, 60), TimeUnit.SECONDS);
            return token;
        }
    }

    /**
     * stable_token 请求体 (snake_case 组件名即 JSON 键名)
     */
    record StableTokenReq(String grant_type, String appid, String secret, boolean force_refresh) {
    }
}
