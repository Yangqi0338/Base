package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.content.domain.config.ChanmamaProperties;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaAccessTokenReqDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaCalendarItemDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaCalendarQueryDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaCasAuthorizeReqDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaCasAuthorizeResponse;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayDetailDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayQueryDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayTrendDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaHotspotDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaJwtPayloadDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaLoginDataDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaLoginResponse;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaResponse;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

/**
 * 蝉妈妈数据源网关
 *
 * <p>负责静默登录、登录态缓存与三项只读接口调用, 上游报文统一由强类型 DTO 承载</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class ChanmamaGateway {

    /**
     * 上游应用标识
     */
    private static final long APP_ID = 10000L;

    /**
     * 上游客户端版本
     */
    private static final String CLIENT_VERSION = "1";

    /**
     * 上游加密版本
     */
    private static final String ENCRYPT_VERSION = "2";

    /**
     * 上游平台标识
     */
    private static final String PLATFORM_ID = "10000";

    /**
     * 连接超时
     * @ext 毫秒
     */
    private static final int CONNECT_TIMEOUT_MILLIS = 10000;

    /**
     * 读取超时
     * @ext 毫秒
     */
    private static final int READ_TIMEOUT_MILLIS = 20000;

    /**
     * 登录态提前过期保护
     * @ext 秒
     */
    private static final long TOKEN_EXPIRE_SAFETY_SECONDS = 300L;

    /**
     * 登录态最小缓存时长
     * @ext 秒
     */
    private static final long MIN_TOKEN_TTL_SECONDS = 60L;

    /**
     * 未登录错误码
     */
    private static final int ERR_NOT_LOGIN = 40004;

    /**
     * CAS 账号或验证码错误码
     */
    private static final int CAS_ERR_BAD_CREDENTIALS = 40100;

    /**
     * 错误信息最大长度
     */
    private static final int MAX_ERROR_MESSAGE_LENGTH = 200;

    private static final String API_CALENDAR = "/v1/hotSpotTracking/marketingCalendar";

    private static final String API_DAY_DETAIL = "/v2/hotSpotTracking/dayDetail";

    private static final String API_DAY_TREND = "/v2/hotSpotTracking/dayTrend";

    private static final String CAS_API_AUTHORIZE = "/v2/cas/authorize";

    private static final String API_ACCESS_TOKEN = "/v1/access/token";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public List<ChanmamaCalendarItemDTO> marketingCalendar(ChanmamaCalendarQueryDTO query) {
        String url = ChanmamaProperties.baseUrl + API_CALENDAR
                + "?start_time=" + encode(query.getStartTime())
                + "&end_time=" + encode(query.getEndTime());
        ChanmamaResponse<List<ChanmamaCalendarItemDTO>> response = execute("GET", url, null,
                new TypeReference<ChanmamaResponse<List<ChanmamaCalendarItemDTO>>>() {
                });
        return response.getData() == null ? List.of() : response.getData();
    }

    public ChanmamaDayDetailDTO dayDetail(ChanmamaDayQueryDTO query) {
        ChanmamaResponse<ChanmamaDayDetailDTO> response = execute("POST",
                ChanmamaProperties.baseUrl + API_DAY_DETAIL, query,
                new TypeReference<ChanmamaResponse<ChanmamaDayDetailDTO>>() {
                });
        return response.getData();
    }

    public ChanmamaDayTrendDTO dayTrend(ChanmamaDayQueryDTO query) {
        ChanmamaResponse<ChanmamaDayTrendDTO> response = execute("POST",
                ChanmamaProperties.baseUrl + API_DAY_TREND, query,
                new TypeReference<ChanmamaResponse<ChanmamaDayTrendDTO>>() {
                });
        return response.getData();
    }

    /**
     * 执行上游请求, 登录态失效时重新登录并重试一次
     *
     * @param method  HTTP 方法
     * @param url     完整地址
     * @param body    POST 请求体
     * @param typeRef 响应类型
     * @param <T>     业务数据类型
     * @return 解析后的响应
     */
    private <T> ChanmamaResponse<T> execute(String method, String url, Object body,
                                            TypeReference<ChanmamaResponse<T>> typeRef) {
        String token = ensureToken();
        ChanmamaResponse<T> response = parse(doHttp(method, url, body, token), typeRef);
        if (response.getErrCode() != null && response.getErrCode() == ERR_NOT_LOGIN) {
            RedisUtil.del(RedisEnum.Key.MARKETING_AUTH_TOKEN.getCode());
            token = login();
            response = parse(doHttp(method, url, body, token), typeRef);
        }
        check(response);
        ensureNotEncrypted(response.getData());
        return response;
    }

    /**
     * 读取登录态, 缺失时静默登录
     *
     * @return 上游登录凭证
     */
    private String ensureToken() {
        String token = RedisUtil.get(RedisEnum.Key.MARKETING_AUTH_TOKEN.getCode());
        if (StrUtil.isNotBlank(token)) {
            return token;
        }
        return login();
    }

    /**
     * 静默登录并缓存登录态
     *
     * @return 上游登录凭证
     */
    private String login() {
        if (StrUtil.isBlank(ChanmamaProperties.username)) {
            throw new BusinessException(BaseErrorCode.PARAM, "营销数据源手机号未配置");
        }
        if (StrUtil.isBlank(ChanmamaProperties.smsCode)) {
            throw new BusinessException(BaseErrorCode.PARAM,
                    "未配置短信验证码, 请人工在蝉妈妈发码后更新 platform.chanmama.sms-code");
        }
        ChanmamaCasAuthorizeReqDTO casRequest = new ChanmamaCasAuthorizeReqDTO();
        casRequest.setAppId(APP_ID);
        casRequest.setMobile(ChanmamaProperties.username);
        casRequest.setDevice("PC");
        casRequest.setGrantType("code");
        casRequest.setCode(ChanmamaProperties.smsCode);
        log.info("营销数据源使用短信验证码登录");
        ChanmamaCasAuthorizeResponse casResponse = parse(
                doCasHttp(ChanmamaProperties.casBaseUrl + CAS_API_AUTHORIZE, casRequest),
                new TypeReference<ChanmamaCasAuthorizeResponse>() {
                });
        checkCas(casResponse);
        String casToken = extractToken(casResponse.getData());
        if (StrUtil.isBlank(casToken)) {
            throw new BusinessException(BaseErrorCode.BUSY, "营销数据源授权未返回有效凭证");
        }
        ChanmamaAccessTokenReqDTO accessRequest = new ChanmamaAccessTokenReqDTO();
        accessRequest.setFromPlatform("");
        accessRequest.setAppId(APP_ID);
        accessRequest.setTimeStamp(System.currentTimeMillis() / 1000);
        accessRequest.setToken(casToken);
        accessRequest.setGrantType("cas");
        ChanmamaLoginResponse accessResponse = parse(
                doHttp("POST", ChanmamaProperties.baseUrl + API_ACCESS_TOKEN, accessRequest, null),
                new TypeReference<ChanmamaLoginResponse>() {
                });
        check(accessResponse);
        String token = extractToken(accessResponse.getData());
        if (StrUtil.isBlank(token)) {
            throw new BusinessException(BaseErrorCode.BUSY, "营销数据源登录未返回有效凭证");
        }
        long ttlSeconds = tokenTtlSeconds(token);
        RedisUtil.set(RedisEnum.Key.MARKETING_AUTH_TOKEN.getCode(), token, ttlSeconds);
        log.info("营销数据源静默登录成功, ttlSeconds={}", ttlSeconds);
        return token;
    }

    /**
     * 发起 HTTP 请求
     *
     * @param method HTTP 方法
     * @param url    完整地址
     * @param body   POST 请求体
     * @param token  登录凭证
     * @return 响应文本
     */
    private String doHttp(String method, String url, Object body, String token) {
        HttpRequest request = "GET".equals(method)
                ? HttpRequest.get(url)
                : HttpRequest.post(url).body(write(body));
        request.header("Content-Type", "application/json")
                .header("X-Client-Hash", ChanmamaProperties.clientHash)
                .header("X-Client-Version", CLIENT_VERSION)
                .header("X-Encrypt-Version", ENCRYPT_VERSION)
                .header("X-Platform-Id", PLATFORM_ID)
                .setConnectionTimeout(CONNECT_TIMEOUT_MILLIS)
                .setReadTimeout(READ_TIMEOUT_MILLIS);
        applyClientId(request);
        if (StrUtil.isNotBlank(token)) {
            request.header("Authorization", token);
        }
        try (HttpResponse response = request.execute()) {
            if (!response.isOk()) {
                throw new BusinessException(BaseErrorCode.BUSY, "营销数据源请求失败: " + response.getStatus());
            }
            return response.body();
        }
    }

    /**
     * 发起 CAS 授权请求
     *
     * @param url  完整地址
     * @param body 授权请求体
     * @return 响应文本
     */
    private String doCasHttp(String url, Object body) {
        HttpRequest request = HttpRequest.post(url).body(write(body));
        request.header("Content-Type", "application/json")
                .setConnectionTimeout(CONNECT_TIMEOUT_MILLIS)
                .setReadTimeout(READ_TIMEOUT_MILLIS);
        applyClientId(request);
        try (HttpResponse response = request.execute()) {
            if (!response.isOk()) {
                throw new BusinessException(BaseErrorCode.BUSY, "营销数据源授权失败: " + response.getStatus());
            }
            return response.body();
        }
    }

    /**
     * 追加客户端标识
     *
     * @param request 上游请求
     */
    private void applyClientId(HttpRequest request) {
        if (StrUtil.isNotBlank(ChanmamaProperties.clientId)) {
            request.header("X-Client-Id", ChanmamaProperties.clientId);
        }
    }

    /**
     * 反序列化响应
     *
     * @param body    响应文本
     * @param typeRef 响应类型
     * @param <T>     响应类型
     * @return 响应对象
     */
    private <T> T parse(String body, TypeReference<T> typeRef) {
        try {
            return OBJECT_MAPPER.readValue(body, typeRef);
        } catch (Exception e) {
            log.warn("营销数据源响应解析失败, bodyLength={}", body == null ? 0 : body.length());
            throw new BusinessException(BaseErrorCode.BUSY, "营销数据源响应解析失败");
        }
    }

    /**
     * 序列化请求体
     *
     * @param body 请求体
     * @return JSON 文本
     */
    private String write(Object body) {
        try {
            return OBJECT_MAPPER.writeValueAsString(body);
        } catch (Exception e) {
            throw new BusinessException(BaseErrorCode.BUSY, "营销数据源请求序列化失败");
        }
    }

    /**
     * URL 参数编码
     *
     * @param value 原始值
     * @return 编码后的值
     */
    private String encode(String value) {
        return URLEncoder.encode(StrUtil.nullToEmpty(value), StandardCharsets.UTF_8);
    }

    /**
     * 校验上游业务错误码
     *
     * @param response 上游响应
     */
    private void check(ChanmamaResponse<?> response) {
        int errCode = response.getErrCode() == null ? -1 : response.getErrCode();
        if (errCode == 0) {
            return;
        }
        String message = StrUtil.maxLength(
                StrUtil.blankToDefault(response.getErrMsg(), "营销数据源返回异常"), MAX_ERROR_MESSAGE_LENGTH);
        throw new BusinessException(BaseErrorCode.BUSY, message);
    }

    /**
     * 校验 CAS 授权错误码
     *
     * @param response CAS 授权响应
     */
    private void checkCas(ChanmamaCasAuthorizeResponse response) {
        int code = response.getCode() == null ? -1 : response.getCode();
        if (code == 0) {
            return;
        }
        String message = code == CAS_ERR_BAD_CREDENTIALS
                ? "账号或验证码错误"
                : StrUtil.blankToDefault(response.getMsg(), "营销数据源授权失败");
        if (message.contains("验证码")) {
            message = "短信验证码无效或已过期, 请重新发送并更新 platform.chanmama.sms-code";
        } else if (message.contains("短信") || message.contains("非常用设备")) {
            message = "账号触发短信认证, 请人工发码后更新 platform.chanmama.sms-code";
        }
        throw new BusinessException(BaseErrorCode.BUSY, StrUtil.maxLength(message, MAX_ERROR_MESSAGE_LENGTH));
    }

    /**
     * 拦截上游加密响应
     *
     * @param data 业务数据
     */
    private void ensureNotEncrypted(Object data) {
        if (data instanceof ChanmamaDayDetailDTO detail && Boolean.TRUE.equals(detail.getIsEncrypt())) {
            throw new BusinessException(BaseErrorCode.BUSY, "营销数据源响应已加密, 暂不支持");
        }
        if (data instanceof ChanmamaDayTrendDTO trend && Boolean.TRUE.equals(trend.getIsEncrypt())) {
            throw new BusinessException(BaseErrorCode.BUSY, "营销数据源响应已加密, 暂不支持");
        }
    }

    /**
     * 提取登录凭证
     *
     * @param data 登录数据
     * @return 登录凭证, 未识别到返回 null
     */
    private String extractToken(ChanmamaLoginDataDTO data) {
        if (data == null) {
            return null;
        }
        if (StrUtil.isNotBlank(data.getToken())) {
            return data.getToken();
        }
        if (StrUtil.isNotBlank(data.getAccessToken())) {
            return data.getAccessToken();
        }
        if (StrUtil.isNotBlank(data.getAuthorization())) {
            return data.getAuthorization();
        }
        return null;
    }

    /**
     * 计算登录态缓存时长
     *
     * @param token 登录凭证
     * @return 缓存秒数
     */
    private long tokenTtlSeconds(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length >= 2) {
                String payloadText = new String(
                        Base64.getUrlDecoder().decode(padBase64(parts[1])), StandardCharsets.UTF_8);
                Long expireTime = OBJECT_MAPPER.readValue(payloadText, ChanmamaJwtPayloadDTO.class).getExp();
                if (expireTime != null) {
                    long ttl = expireTime - System.currentTimeMillis() / 1000 - TOKEN_EXPIRE_SAFETY_SECONDS;
                    return Math.max(ttl, MIN_TOKEN_TTL_SECONDS);
                }
            }
        } catch (Exception e) {
            log.debug("营销数据源登录态过期时间解析失败, 使用默认缓存时长");
        }
        return Math.max(ChanmamaProperties.tokenTtlSeconds, MIN_TOKEN_TTL_SECONDS);
    }

    /**
     * 补齐 Base64URL 填充
     *
     * @param text Base64URL 文本
     * @return 带填充的文本
     */
    private String padBase64(String text) {
        int remainder = text.length() % 4;
        return remainder == 0 ? text : text + "=".repeat(4 - remainder);
    }

}
