package com.newzkl.platform.base.common.core.wechat;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 微信小程序 API 静态门面
 *
 * <p>统一封装所有对微信服务端的调用；凭据从 {@link WxProperties} 静态字段读取，无需调用方传入。
 * 遇 token 失效（{@link WxProperties#ERRCODE_INVALID_TOKEN}）时自动强刷一次，对调用方透明。</p>
 *
 * <p>安全约束：access_token 不打印到日志；请求体由调用方控制，不在此二次记录。</p>
 *
 * @author KC
 */
@Slf4j
public final class WxMethod {

    // ─── API URL 常量 ─────────────────────────────────────────────────────────

    private static final String WX_BASE = "https://api.weixin.qq.com";

    /**
     * stable_token 接口地址（供测试 mock）
     */
    static final String STABLE_TOKEN_URL          = WX_BASE + "/cgi-bin/stable_token";
    private static final String URL_CODE2SESSION   = WX_BASE + "/sns/jscode2session";
    private static final String URL_GET_USER_PHONE = WX_BASE + "/wxa/business/getuserphonenumber";
    private static final String URL_GET_WXACODE    = WX_BASE + "/wxa/getwxacode";
    private static final String URL_GET_ORDER_LIST = WX_BASE + "/wxa/sec/order/get_order_list";
    private static final String URL_UPLOAD_SHIPPING= WX_BASE + "/wxa/sec/order/upload_shipping_info";

    private static final int TIMEOUT_MS = 10_000;

    private WxMethod() {
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Token
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * 取 access_token
     *
     * <p>走 {@code stable_token} 接口：非强刷模式下有效期内重复调用返回同一 token，
     * 旧 token 不因新取而失效，多实例并发安全。按 appid 分键缓存，提前
     * {@link WxProperties#expireAheadSeconds} 秒过期。</p>
     *
     * @param forceRefresh true 跳过缓存强制刷新（40001 重试时用）
     * @return access_token
     */
    public static String accessToken(boolean forceRefresh) {
        String appId = WxProperties.appId;
        String secret = WxProperties.secret;
        ThrowsException.isTrue(StrUtil.isBlank(appId) || StrUtil.isBlank(secret),
                BaseErrorCode.CUSTOM, "微信小程序 appid/secret 未配置");
        String cacheKey = RedisEnum.Key.WX_ACCESS_TOKEN.getCode(appId);
        if (!forceRefresh) {
            String cached = RedisUtil.get(cacheKey);
            if (StrUtil.isNotBlank(cached)) {
                return cached;
            }
        }
        StableTokenReq req = new StableTokenReq(WxEnum.GrantType.CLIENT_CREDENTIAL.getCode(), appId, secret, forceRefresh);
        StableTokenResp resp = postJson(STABLE_TOKEN_URL, req, StableTokenResp.class);
        int errcode = resp.getErrcode() != null ? resp.getErrcode() : 0;
        if (errcode != 0) {
            log.error("stable_token 获取失败 appId={}, errcode={}, errmsg={}", appId, errcode, resp.getErrmsg());
            ThrowsException.exception(BaseErrorCode.REMOTE, "微信凭证获取失败: " + errcode);
        }
        String token = resp.getAccess_token();
        long expiresIn = resp.getExpires_in() != null ? resp.getExpires_in() : 7200L;
        RedisUtil.set(cacheKey, token,
                Math.max(expiresIn - WxProperties.expireAheadSeconds, 60L), TimeUnit.SECONDS);
        return token;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 登录 / 手机号
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * code2Session：用登录临时凭证换 openid/unionid
     *
     * <p>入参 bean 经 camelCase→snake_case 转换后作为 GET form 参数，
     * 与微信接口字段名（appid/js_code/grant_type）对齐。</p>
     *
     * @param wxCode 微信登录临时凭证（wx.login 获取）
     * @return {@link WxSession}
     */
    public static WxSession code2Session(String wxCode) {
        ThrowsException.isBlank(wxCode, "微信登录凭证不能为空");
        Code2SessionReq req = new Code2SessionReq(
                WxProperties.appId, WxProperties.secret, wxCode,
                WxEnum.GrantType.AUTHORIZATION_CODE.getCode());
        Map<String, Object> form = BeanUtil.beanToMap(req, new LinkedHashMap<>(), false,
                StrUtil::toUnderlineCase);
        Code2SessionResp resp = getForm(URL_CODE2SESSION, form, Code2SessionResp.class);
        Integer errcode = resp.getErrcode();
        if (errcode != null && errcode != 0) {
            log.error("code2Session 失败 errcode={}, errmsg={}", errcode, resp.getErrmsg());
            ThrowsException.exception(BaseErrorCode.REMOTE, "微信授权失败: " + resp.getErrmsg());
        }
        String openId = resp.getOpenid();
        ThrowsException.isTrue(StrUtil.isBlank(openId), BaseErrorCode.REMOTE, "微信授权失败: openId 为空");
        return new WxSession(openId, resp.getUnionid());
    }

    /**
     * 手机号授权：用 phoneCode 换纯手机号（遇 40001 自动强刷重试一次）
     *
     * @param phoneCode 手机号授权凭证（open-type=getPhoneNumber 获取）
     * @return 纯手机号
     */
    public static String code2Phone(String phoneCode) {
        ThrowsException.isBlank(phoneCode, "微信手机号授权凭证不能为空");
        String phone = requestPhone(phoneCode, false);
        ThrowsException.isTrue(StrUtil.isBlank(phone), BaseErrorCode.REMOTE, "微信授权失败: 手机号为空");
        return phone;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 小程序码
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * 生成小程序码（getwxacode；遇 40001 自动强刷重试一次）
     *
     * <p>path 超过 {@link WxProperties#WXACODE_PATH_MAX_LENGTH} 字符时抛 {@link BaseErrorCode#PARAM}，
     * 微信侧硬限。</p>
     *
     * @param req 入参（path 必填，其余参数 null 时回退 {@link WxProperties} 默认值）
     * @return 码图二进制（jpeg）
     */
    public static byte[] getWxacode(WxWxacode req) {
        return getWxacodeInternal(req, false);
    }

    /**
     * 生成小程序码（快捷入口：仅需 path，其余参数取 {@link WxProperties} 默认值）
     *
     * @param path 页面路径含 query，不超过 {@link WxProperties#WXACODE_PATH_MAX_LENGTH} 字符
     * @return 码图二进制（jpeg）
     */
    public static byte[] getWxacode(String path) {
        return getWxacode(WxWxacode.of(path));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 发货信息管理
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * 查询订单列表（遇 40001 自动强刷重试一次）
     *
     * @param body 请求体
     * @return 微信原始响应
     */
    public static JSONObject getOrderList(JSONObject body) {
        return postWithToken(URL_GET_ORDER_LIST, body, false);
    }

    /**
     * 发货信息录入（遇 40001 自动强刷重试一次）
     *
     * @param body 请求体
     * @return 微信原始响应
     */
    public static JSONObject uploadShippingInfo(JSONObject body) {
        return postWithToken(URL_UPLOAD_SHIPPING, body, false);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 内部辅助
    // ─────────────────────────────────────────────────────────────────────────

    private static String requestPhone(String phoneCode, boolean tokenRefreshed) {
        String token = accessToken(tokenRefreshed);
        String url = URL_GET_USER_PHONE + "?access_token=" + token;
        PhoneResp resp = postJson(url, new PhoneReq(phoneCode), PhoneResp.class);
        int errcode = resp.getErrcode() != null ? resp.getErrcode() : 0;
        if (errcode == WxProperties.ERRCODE_INVALID_TOKEN && !tokenRefreshed) {
            return requestPhone(phoneCode, true);
        }
        if (errcode != 0) {
            log.error("getuserphonenumber 失败 errcode={}, errmsg={}", errcode, resp.getErrmsg());
            ThrowsException.exception(BaseErrorCode.REMOTE, "微信授权失败: " + resp.getErrmsg());
        }
        PhoneInfo phoneInfo = resp.getPhone_info();
        ThrowsException.isTrue(phoneInfo == null, BaseErrorCode.REMOTE, "微信授权失败: 手机号信息为空");
        return phoneInfo.getPurePhoneNumber();
    }

    private static byte[] getWxacodeInternal(WxWxacode req, boolean tokenRefreshed) {
        String path = req.path();
        if (path != null && path.length() > WxProperties.WXACODE_PATH_MAX_LENGTH) {
            ThrowsException.exception(BaseErrorCode.PARAM, "path 超过微信128字符上限");
        }
        String envVersion = req.envVersion() != null ? req.envVersion() : WxProperties.envVersion;
        boolean checkPath = req.checkPath() != null ? req.checkPath() : WxProperties.checkPath;
        Integer width = req.width() != null ? req.width() : WxProperties.width;
        WxacodeReq wxacodeReq = new WxacodeReq(path, envVersion, checkPath, width);
        String token = accessToken(tokenRefreshed);
        String url = URL_GET_WXACODE + "?access_token=" + token;
        try (HttpResponse resp = HttpRequest.post(url)
                .body(JSONUtil.toJsonStr(wxacodeReq))
                .timeout(TIMEOUT_MS)
                .execute()) {
            String contentType = resp.header("Content-Type");
            if (contentType != null && contentType.contains("image")) {
                return resp.bodyBytes();
            }
            WxacodeErrResp errResp = JSONUtil.toBean(resp.body(), WxacodeErrResp.class);
            int errcode = errResp.getErrcode() != null ? errResp.getErrcode() : 0;
            if (errcode == WxProperties.ERRCODE_INVALID_TOKEN && !tokenRefreshed) {
                log.warn("getwxacode token 失效, 强刷重试 path={}", path);
                return getWxacodeInternal(req, true);
            }
            log.warn("getwxacode 失败 path={}, errcode={}, errmsg={}", path, errcode, errResp.getErrmsg());
            ThrowsException.exception(BaseErrorCode.CUSTOM, "小程序码生成失败: " + errcode);
            return null; // unreachable
        }
    }

    private static JSONObject postWithToken(String url, JSONObject body, boolean tokenRefreshed) {
        String token = accessToken(tokenRefreshed);
        String fullUrl = url + "?access_token=" + token;
        String bodyStr = postRaw(fullUrl, body.toString());
        WxBaseResp base = JSONUtil.toBean(bodyStr, WxBaseResp.class);
        if (Integer.valueOf(WxProperties.ERRCODE_INVALID_TOKEN).equals(base.getErrcode()) && !tokenRefreshed) {
            log.warn("微信 token 失效, 强刷重试 url={}", url);
            return postWithToken(url, body, true);
        }
        return JSONUtil.parseObj(bodyStr);
    }

    /**
     * POST JSON 并反序列化为目标类型
     */
    private static <T> T postJson(String url, Object reqBody, Class<T> respType) {
        String bodyStr = postRaw(url, JSONUtil.toJsonStr(reqBody));
        return JSONUtil.toBean(bodyStr, respType);
    }

    /**
     * GET form 参数并反序列化为目标类型
     */
    private static <T> T getForm(String url, Map<String, Object> form, Class<T> respType) {
        try (HttpResponse response = HttpRequest.get(url)
                .form(form)
                .timeout(TIMEOUT_MS)
                .execute()) {
            return JSONUtil.toBean(response.body(), respType);
        }
    }

    /**
     * 底层 POST：发送 JSON body，返回原始响应字符串
     */
    private static String postRaw(String url, String jsonBody) {
        try (HttpResponse response = HttpRequest.post(url)
                .body(jsonBody)
                .timeout(TIMEOUT_MS)
                .execute()) {
            return response.body();
        }
    }

    // ─── 内部响应/请求实体（Hutool 反序列化需 no-arg 构造 + setter，故用 @Data；字段名匹配微信 JSON key）───

    /**
     * stable_token 请求体（grant_type/appid/secret/force_refresh 为微信原始字段名）
     */
    record StableTokenReq(String grant_type, String appid, String secret, boolean force_refresh) {
    }

    /**
     * code2Session GET form 参数 bean（appid/secret/jsCode/grantType 经 camelCase→snake_case 转换）
     */
    record Code2SessionReq(String appid, String secret, String jsCode, String grantType) {
    }

    /**
     * getuserphonenumber 请求体
     */
    record PhoneReq(String code) {
    }

    /**
     * getwxacode 请求体（字段名匹配微信 JSON key）
     */
    record WxacodeReq(String path, String env_version, boolean check_path, Integer width) {
    }

    /**
     * stable_token 响应
     */
    @Data
    static class StableTokenResp extends WxBaseResp {
        private String access_token;
        private Long expires_in;
    }

    /**
     * code2Session 响应
     */
    @Data
    static class Code2SessionResp extends WxBaseResp {
        private String openid;
        private String unionid;
    }

    /**
     * phone_info 嵌套对象（微信字段名为 purePhoneNumber，camelCase）
     */
    @Data
    static class PhoneInfo {
        private String purePhoneNumber;
    }

    /**
     * getuserphonenumber 响应
     */
    @Data
    static class PhoneResp extends WxBaseResp {
        private PhoneInfo phone_info;
    }

    /**
     * getwxacode 错误响应（正常响应为 image 二进制）；alias of WxBaseResp
     */
    static class WxacodeErrResp extends WxBaseResp {
    }

    public record WxWxacode(String path, String envVersion, Boolean checkPath, Integer width) {

        /**
         * 仅 path，其余参数回退配置默认
         *
         * @param path 页面路径含 query
         * @return 入参实体
         */
        public static WxWxacode of(String path) {
            return new WxWxacode(path, null, null, null);
        }
    }

    /**
     * 通用微信响应基类（errcode/errmsg，所有 Resp 均继承）
     */
    @Data
    static class WxBaseResp {
        private Integer errcode;
        private String errmsg;
    }
}
