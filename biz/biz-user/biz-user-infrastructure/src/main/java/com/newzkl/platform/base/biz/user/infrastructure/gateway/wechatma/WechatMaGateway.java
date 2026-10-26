package com.newzkl.platform.base.biz.user.infrastructure.gateway.wechatma;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 微信小程序出站网关
 *
 * <p>access_token 走 {@code stable_token} 接口(并发安全、旧 token 不失效),
 * redis 缓存提前 300s 过期; 码图走 {@code getwxacode}(path 128 字符带 query, 前端 onLoad
 * 直取参数), 按响应 Content-Type 分流(成功 image/jpeg 二进制, 失败 JSON errcode/errmsg;
 * appid 终身 10 万额度用尽时微信返回非零 errcode, 同样落此分支抛业务异常)。HTTP 用 hutool
 * (码图为二进制响应需 Content-Type 分流, 非本仓 Forest JSON 先例场景)。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WechatMaGateway {

    private static final String API_BASE = "https://api.weixin.qq.com";

    /**
     * 微信侧 token 失效码, 命中强制刷新后重试一次
     */
    private static final int ERRCODE_INVALID_TOKEN = 40001;

    private final WxMaConfig config;

    /**
     * 取 access_token(缓存优先)
     *
     * @param forceRefresh true 跳过缓存强制刷新(40001 重试用)
     * @return access_token
     */
    public String accessToken(boolean forceRefresh) {
        if (!forceRefresh) {
            String cached = RedisUtil.get(RedisEnum.Key.WX_MA_ACCESS_TOKEN.getCode());
            if (StrUtil.isNotBlank(cached)) {
                return cached;
            }
        }
        String appid = config.getAppId();
        String secret = config.getSecret();
        if (StrUtil.isBlank(appid) || StrUtil.isBlank(secret)) {
            throw new PlatformException(BaseErrorCode.CUSTOM,
                    "微信小程序 appid/secret 未配置(wx.ma.app-id/wx.ma.secret)");
        }
        String body = JSONUtil.toJsonStr(new StableTokenReq(
                "client_credential", appid, secret, forceRefresh));
        JSONObject json = postJson(API_BASE + "/cgi-bin/stable_token", body);
        int errcode = json.getInt("errcode", 0);
        if (errcode != 0) {
            log.warn("stable_token 获取失败, errcode={}, errmsg={}", errcode, json.getStr("errmsg"));
            throw new PlatformException(BaseErrorCode.CUSTOM, "微信凭证获取失败: " + errcode);
        }
        String token = json.getStr("access_token");
        long expiresIn = json.getLong("expires_in", 7200L);
        RedisUtil.set(RedisEnum.Key.WX_MA_ACCESS_TOKEN.getCode(), token,
                Math.max(expiresIn - 300, 60), TimeUnit.SECONDS);
        return token;
    }

    /**
     * 取小程序码(getwxacode, path ≤128 字符可带 query)
     *
     * @param path 页面路径含 query(如 pages/home/index?inviteCode=xx)
     * @return 码图二进制(jpeg)
     */
    public byte[] getWxacode(String path) {
        return getWxacode(path, false);
    }

    private byte[] getWxacode(String path, boolean tokenRefreshed) {
        WxacodeReq req = new WxacodeReq(path, config.getEnvVersion(),
                config.isCheckPath(), config.getWidth());
        String url = API_BASE + "/wxa/getwxacode?access_token=" + accessToken(false);
        try (HttpResponse resp = HttpRequest.post(url)
                .body(JSONUtil.toJsonStr(req))
                .execute()) {
            String contentType = resp.header("Content-Type");
            if (contentType != null && contentType.contains("image")) {
                return resp.bodyBytes();
            }
            JSONObject json = JSONUtil.parseObj(resp.body());
            int errcode = json.getInt("errcode", 0);
            String errmsg = json.getStr("errmsg");
            log.warn("getwxacode 失败, path={}, errcode={}, errmsg={}", path, errcode, errmsg);
            if (errcode == ERRCODE_INVALID_TOKEN && !tokenRefreshed) {
                accessToken(true);
                return getWxacode(path, true);
            }
            throw new PlatformException(BaseErrorCode.CUSTOM, "小程序码生成失败: " + errcode);
        }
    }

    private JSONObject postJson(String url, String body) {
        try (HttpResponse resp = HttpRequest.post(url)
                .body(body)
                .execute()) {
            return JSONUtil.parseObj(resp.body());
        }
    }

    /**
     * stable_token 请求体(snake_case 组件名即 JSON 键名)
     */
    record StableTokenReq(String grant_type, String appid, String secret, boolean force_refresh) {
    }

    /**
     * getwxacode 请求体(snake_case 组件名即 JSON 键名)
     */
    record WxacodeReq(String path, String env_version, boolean check_path, Integer width) {
    }
}
