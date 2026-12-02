package com.newzkl.platform.base.common.core.wechat;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

/**
 * 微信 access_token 统一获取
 *
 * <p>走 {@code stable_token} 接口: 非强刷模式下有效期内重复调用返回同一 token, 旧 token 不因新取而失效,
 * 故多实例并发安全。按 appid 分键缓存, 提前 300s 过期。appid/secret 由调用方传入, 本类不持有凭证。</p>
 *
 * <p>调用方遇微信 40001(token 失效) 时以 {@code forceRefresh=true} 再取一次后重试。</p>
 *
 * @author KC
 */
@Slf4j
public final class WxTokenMethod {

    /**
     * stable_token 接口地址
     */
    static final String STABLE_TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/stable_token";

    /**
     * 微信侧 token 失效码
     */
    public static final int ERRCODE_INVALID_TOKEN = 40001;

    /**
     * 缓存提前过期秒数
     */
    private static final long EXPIRE_AHEAD_SECONDS = 300L;

    /**
     * 请求超时毫秒数
     */
    private static final int TIMEOUT_MS = 10_000;

    private WxTokenMethod() {
    }

    /**
     * 取 access_token
     *
     * @param appId        小程序 appid
     * @param secret       小程序 secret
     * @param forceRefresh true 跳过缓存强制刷新(40001 重试用)
     * @return access_token
     */
    public static String accessToken(String appId, String secret, boolean forceRefresh) {
        ThrowsException.isTrue(StrUtil.isBlank(appId) || StrUtil.isBlank(secret), BaseErrorCode.CUSTOM,
                "微信小程序 appid/secret 未配置");
        String cacheKey = RedisEnum.Key.WX_ACCESS_TOKEN.getCode(appId);
        if (!forceRefresh) {
            String cached = RedisUtil.get(cacheKey);
            if (StrUtil.isNotBlank(cached)) {
                return cached;
            }
        }
        String body = JSONUtil.toJsonStr(new StableTokenReq("client_credential", appId, secret, forceRefresh));
        try (HttpResponse response = HttpRequest.post(STABLE_TOKEN_URL)
                .body(body)
                .timeout(TIMEOUT_MS)
                .execute()) {
            JSONObject json = JSONUtil.parseObj(response.body());
            int errcode = json.getInt("errcode", 0);
            if (errcode != 0) {
                log.error("stable_token 获取失败 appId={}, errcode={}, errmsg={}", appId, errcode, json.getStr("errmsg"));
                ThrowsException.exception(BaseErrorCode.REMOTE, "微信凭证获取失败: " + errcode);
            }
            String token = json.getStr("access_token");
            long expiresIn = json.getLong("expires_in", 7200L);
            RedisUtil.set(cacheKey, token, Math.max(expiresIn - EXPIRE_AHEAD_SECONDS, 60L), TimeUnit.SECONDS);
            return token;
        }
    }

    /**
     * stable_token 请求体(snake_case 组件名即 JSON 键名)
     */
    record StableTokenReq(String grant_type, String appid, String secret, boolean force_refresh) {
    }
}
