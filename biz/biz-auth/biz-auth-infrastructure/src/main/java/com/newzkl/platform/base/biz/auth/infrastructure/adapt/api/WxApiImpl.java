package com.newzkl.platform.base.biz.auth.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.auth.domain.adapt.api.WxApi;
import com.newzkl.platform.base.biz.auth.model.oauth.dto.WxSessionDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.HuiFuProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 微信小程序 code2Session 实现
 *
 * <p>微信 {@code GET /sns/jscode2session} 无签名, 直接用 hutool HTTP 调用。
 * 参考 adopt-chicken {@code WxMethod.code2Session} 的换码语义。</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class WxApiImpl implements WxApi {

    private static final String CODE2SESSION_URL = "https://api.weixin.qq.com/sns/jscode2session";
    private static final String STABLE_TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/stable_token";
    private static final String GET_PHONE_URL = "https://api.weixin.qq.com/wxa/business/getuserphonenumber";
    private static final int ERRCODE_INVALID_TOKEN = 40001;

    @Override
    public WxSessionDTO code2Session(String wxCode) {
        ThrowsException.isBlank(wxCode, "微信登录凭证不能为空");
        try (HttpResponse response = HttpRequest.get(CODE2SESSION_URL)
                .form("appid", HuiFuProperties.wxAppId)
                .form("secret", HuiFuProperties.wxAppSecret)
                .form("js_code", wxCode)
                .form("grant_type", "authorization_code")
                .timeout(10_000)
                .execute()) {
            String body = response.body();
            JSONObject json = JSONUtil.parseObj(body);
            Integer errcode = json.getInt("errcode");
            if (errcode != null && errcode != 0) {
                log.error("code2Session 失败 errcode={}, errmsg={}", errcode, json.getStr("errmsg"));
                ThrowsException.exception(BaseErrorCode.REMOTE, "微信授权失败: " + json.getStr("errmsg"));
            }
            String openId = json.getStr("openid");
            ThrowsException.isTrue(StrUtil.isBlank(openId), BaseErrorCode.REMOTE, "微信授权失败: openId 为空");
            WxSessionDTO dto = new WxSessionDTO();
            dto.setOpenId(openId);
            dto.setUnionId(json.getStr("unionid"));
            return dto;
        }
    }

    @Override
    public String code2Phone(String phoneCode) {
        ThrowsException.isBlank(phoneCode, "微信手机号授权凭证不能为空");
        String phone = requestPhone(phoneCode, false);
        ThrowsException.isTrue(StrUtil.isBlank(phone), BaseErrorCode.REMOTE, "微信授权失败: 手机号为空");
        return phone;
    }

    /**
     * 调微信 getuserphonenumber 换手机号
     *
     * <p>token 失效(40001)时强刷一次重试</p>
     *
     * @param phoneCode      手机号授权凭证
     * @param tokenRefreshed 是否已强刷过 token
     * @return 纯手机号
     */
    private String requestPhone(String phoneCode, boolean tokenRefreshed) {
        String url = GET_PHONE_URL + "?access_token=" + accessToken(false);
        try (HttpResponse response = HttpRequest.post(url)
                .body(JSONUtil.toJsonStr(new PhoneReq(phoneCode)))
                .timeout(10_000)
                .execute()) {
            JSONObject json = JSONUtil.parseObj(response.body());
            int errcode = json.getInt("errcode", 0);
            if (errcode == ERRCODE_INVALID_TOKEN && !tokenRefreshed) {
                accessToken(true);
                return requestPhone(phoneCode, true);
            }
            if (errcode != 0) {
                log.error("getuserphonenumber 失败 errcode={}, errmsg={}", errcode, json.getStr("errmsg"));
                ThrowsException.exception(BaseErrorCode.REMOTE, "微信授权失败: " + json.getStr("errmsg"));
            }
            JSONObject phoneInfo = json.getJSONObject("phone_info");
            ThrowsException.isTrue(phoneInfo == null, BaseErrorCode.REMOTE, "微信授权失败: 手机号信息为空");
            return phoneInfo.getStr("purePhoneNumber");
        }
    }

    /**
     * 取 access_token(缓存优先, stable_token 接口)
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
     * stable_token 请求体(snake_case 组件名即 JSON 键名)
     */
    record StableTokenReq(String grant_type, String appid, String secret, boolean force_refresh) {
    }

    /**
     * getuserphonenumber 请求体(snake_case 组件名即 JSON 键名)
     */
    record PhoneReq(String code) {
    }
}
