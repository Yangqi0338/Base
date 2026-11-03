package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.api.ChanmamaApi;
import com.newzkl.platform.base.biz.content.domain.config.ChanmamaProperties;
import com.newzkl.platform.base.biz.content.model.req.ChanmamaCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.ChanmamaDayReq;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayTrendRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaHotspotRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaTrendPointRes;
import com.newzkl.platform.base.common.core.model.enums.CacheKey;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 蝉妈妈数据源网关
 *
 * <p>负责静默登录、登录态缓存与三项只读接口调用, 所有上游异常统一转为业务异常</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class ChanmamaGateway implements ChanmamaApi {

    /**
     * 上游应用标识
     */
    private static final long APP_ID = 10000L;

    /**
     * 上游客户端哈希
     */
    private static final String CLIENT_HASH = "292cb2300759a95587e83c3f9cfb529b8ef328bc";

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
     * 错误信息最大长度
     */
    private static final int MAX_ERROR_MESSAGE_LENGTH = 200;

    private static final String API_CALENDAR = "/v1/hotSpotTracking/marketingCalendar";

    private static final String API_DAY_DETAIL = "/v2/hotSpotTracking/dayDetail";

    private static final String API_DAY_TREND = "/v2/hotSpotTracking/dayTrend";

    private static final String API_LOGIN = "/v1/login/token";

    @Override
    public List<ChanmamaCalendarRes> marketingCalendar(ChanmamaCalendarReq req) {
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("start_time", req.getStartTime());
        query.put("end_time", req.getEndTime());
        JSONObject root = execute("GET", API_CALENDAR, query, null);
        return parseCalendar(root);
    }

    @Override
    public ChanmamaDayDetailRes dayDetail(ChanmamaDayReq req) {
        JSONObject root = execute("POST", API_DAY_DETAIL, null, dayBody(req));
        return parseDayDetail(root);
    }

    @Override
    public ChanmamaDayTrendRes dayTrend(ChanmamaDayReq req) {
        JSONObject root = execute("POST", API_DAY_TREND, null, dayBody(req));
        return parseDayTrend(root);
    }

    /**
     * 组装单日接口请求体
     *
     * @param req 单日查询入参
     * @return 上游字段请求体
     */
    private Map<String, Object> dayBody(ChanmamaDayReq req) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("day", req.getDay());
        body.put("title", req.getTitle());
        body.put("festival_type", req.getFestivalType());
        return body;
    }

    /**
     * 执行上游请求, 登录态失效时重新登录并重试一次
     *
     * @param method HTTP 方法
     * @param path   上游路径
     * @param query  GET 参数
     * @param body   POST 请求体
     * @return 解析后的响应根对象
     */
    private JSONObject execute(String method, String path, Map<String, Object> query, Map<String, Object> body) {
        String token = ensureToken();
        JSONObject root = parseRoot(doHttp(method, path, query, body, token));
        if (root.getInt("errCode", -1) == ERR_NOT_LOGIN) {
            RedisUtil.del(CacheKey.CHANMAMA_AUTH_TOKEN);
            token = login();
            root = parseRoot(doHttp(method, path, query, body, token));
        }
        check(root);
        ensureNotEncrypted(root);
        return root;
    }

    /**
     * 读取登录态, 缺失时静默登录
     *
     * @return 上游登录凭证
     */
    private String ensureToken() {
        String token = RedisUtil.get(CacheKey.CHANMAMA_AUTH_TOKEN);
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
        if (StrUtil.isBlank(ChanmamaProperties.username) || StrUtil.isBlank(ChanmamaProperties.password)) {
            throw new BusinessException(BaseErrorCode.PARAM, "蝉妈妈账号未配置");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("appId", APP_ID);
        body.put("timeStamp", System.currentTimeMillis() / 1000);
        body.put("from_platform", "");
        body.put("username", ChanmamaProperties.username);
        body.put("password", DigestUtil.md5Hex(ChanmamaProperties.password));
        JSONObject root = parseRoot(doHttp("POST", API_LOGIN, null, body, null));
        check(root);
        String token = extractToken(root);
        if (StrUtil.isBlank(token)) {
            throw new BusinessException(BaseErrorCode.BUSY, "蝉妈妈登录未返回有效凭证");
        }
        long ttlSeconds = tokenTtlSeconds(token);
        RedisUtil.set(CacheKey.CHANMAMA_AUTH_TOKEN, token, ttlSeconds);
        log.info("蝉妈妈静默登录成功, ttlSeconds={}", ttlSeconds);
        return token;
    }

    /**
     * 发起 HTTP 请求
     *
     * @param method HTTP 方法
     * @param path   上游路径
     * @param query  GET 参数
     * @param body   POST 请求体
     * @param token  登录凭证, 登录接口为空
     * @return 响应文本
     */
    private String doHttp(String method, String path, Map<String, Object> query, Map<String, Object> body, String token) {
        HttpRequest request = "GET".equals(method)
                ? HttpRequest.get(ChanmamaProperties.baseUrl + path).form(query)
                : HttpRequest.post(ChanmamaProperties.baseUrl + path).body(JSONUtil.toJsonStr(body));
        request.header("Content-Type", "application/json")
                .header("X-Client-Hash", CLIENT_HASH)
                .header("X-Client-Version", CLIENT_VERSION)
                .header("X-Encrypt-Version", ENCRYPT_VERSION)
                .header("X-Platform-Id", PLATFORM_ID)
                .setConnectionTimeout(CONNECT_TIMEOUT_MILLIS)
                .setReadTimeout(READ_TIMEOUT_MILLIS);
        if (StrUtil.isNotBlank(token)) {
            request.header("Authorization", token);
        }
        try (HttpResponse response = request.execute()) {
            if (!response.isOk()) {
                throw new BusinessException(BaseErrorCode.BUSY, "蝉妈妈上游请求失败: " + response.getStatus());
            }
            return response.body();
        }
    }

    /**
     * 解析响应根对象
     *
     * @param body 响应文本
     * @return JSON 根对象
     */
    private JSONObject parseRoot(String body) {
        try {
            return JSONUtil.parseObj(body);
        } catch (Exception e) {
            log.warn("蝉妈妈响应解析失败, bodyLength={}", body == null ? 0 : body.length());
            throw new BusinessException(BaseErrorCode.BUSY, "蝉妈妈响应解析失败");
        }
    }

    /**
     * 校验上游业务错误码
     *
     * @param root 响应根对象
     */
    private void check(JSONObject root) {
        int errCode = root.getInt("errCode", -1);
        if (errCode == 0) {
            return;
        }
        String message = StrUtil.maxLength(root.getStr("errMsg", "蝉妈妈上游返回异常"), MAX_ERROR_MESSAGE_LENGTH);
        throw new BusinessException(BaseErrorCode.BUSY, message);
    }

    /**
     * 拦截上游加密响应
     *
     * @param root 响应根对象
     */
    private void ensureNotEncrypted(JSONObject root) {
        Object data = root.get("data");
        if (data instanceof JSONObject dataObject && Boolean.TRUE.equals(dataObject.getBool("is_encrypt"))) {
            throw new BusinessException(BaseErrorCode.BUSY, "蝉妈妈响应已加密, 暂不支持");
        }
    }

    /**
     * 从登录响应提取登录凭证
     *
     * @param root 登录响应根对象
     * @return 登录凭证, 未识别到返回 null
     */
    private String extractToken(JSONObject root) {
        Object data = root.get("data");
        if (data instanceof CharSequence text) {
            return StrUtil.trim(text.toString());
        }
        if (data instanceof JSONObject dataObject) {
            for (String key : List.of("token", "access_token", "accessToken", "authorization")) {
                String token = dataObject.getStr(key);
                if (StrUtil.isNotBlank(token)) {
                    return token;
                }
            }
        }
        for (String key : List.of("token", "access_token", "accessToken", "authorization")) {
            String token = root.getStr(key);
            if (StrUtil.isNotBlank(token)) {
                return token;
            }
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
                String payloadText = new String(Base64.getUrlDecoder().decode(padBase64(parts[1])), StandardCharsets.UTF_8);
                Long expireTime = JSONUtil.parseObj(payloadText).getLong("exp");
                if (expireTime != null) {
                    long ttl = expireTime - System.currentTimeMillis() / 1000 - TOKEN_EXPIRE_SAFETY_SECONDS;
                    return Math.max(ttl, MIN_TOKEN_TTL_SECONDS);
                }
            }
        } catch (Exception e) {
            log.debug("蝉妈妈登录态过期时间解析失败, 使用默认缓存时长");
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

    /**
     * 解析营销日历
     *
     * @param root 响应根对象
     * @return 日历节点列表
     */
    private List<ChanmamaCalendarRes> parseCalendar(JSONObject root) {
        Object data = root.get("data");
        if (!(data instanceof JSONArray items)) {
            return List.of();
        }
        List<ChanmamaCalendarRes> result = new ArrayList<>(items.size());
        for (Object item : items) {
            if (!(item instanceof JSONObject itemObject)) {
                continue;
            }
            ChanmamaCalendarRes res = new ChanmamaCalendarRes();
            res.setDay(itemObject.getLong("day"));
            res.setEndDay(itemObject.getLong("end_day"));
            res.setFestivalType(itemObject.getInt("festival_type"));
            res.setRangeText(itemObject.getStr("range_text"));
            res.setShowSurgeTag(itemObject.getInt("show_surge_tag"));
            res.setTitle(itemObject.getStr("title"));
            result.add(res);
        }
        return result;
    }

    /**
     * 解析单日热点详情
     *
     * @param root 响应根对象
     * @return 热点详情
     */
    private ChanmamaDayDetailRes parseDayDetail(JSONObject root) {
        ChanmamaDayDetailRes res = new ChanmamaDayDetailRes();
        JSONObject data = root.getJSONObject("data");
        if (data == null) {
            res.setHotspots(List.of());
            return res;
        }
        res.setHotspots(parseHotspots(data.getJSONArray("hotspots")));
        res.setIsBi(data.getInt("is_bi"));
        res.setIsCy(data.getInt("is_cy"));
        return res;
    }

    /**
     * 解析单日趋势
     *
     * @param root 响应根对象
     * @return 趋势数据
     */
    private ChanmamaDayTrendRes parseDayTrend(JSONObject root) {
        ChanmamaDayTrendRes res = new ChanmamaDayTrendRes();
        JSONObject data = root.getJSONObject("data");
        if (data == null) {
            res.setTrends(List.of());
            res.setLastYearTrends(List.of());
            return res;
        }
        res.setTrends(parseTrendPoints(data.getJSONArray("trends")));
        res.setLastYearTrends(parseTrendPoints(data.getJSONArray("last_year_trends")));
        return res;
    }

    /**
     * 解析热点列表
     *
     * @param items 上游热点数组
     * @return 热点列表, 永不为 null
     */
    private List<ChanmamaHotspotRes> parseHotspots(JSONArray items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<ChanmamaHotspotRes> result = new ArrayList<>(items.size());
        for (Object item : items) {
            if (!(item instanceof JSONObject itemObject)) {
                continue;
            }
            ChanmamaHotspotRes res = new ChanmamaHotspotRes();
            res.setCreateTime(itemObject.getLong("create_time"));
            res.setHotInnerType(itemObject.getInt("hot_inner_type"));
            res.setHotScore(itemObject.getLong("hot_score"));
            res.setHotType(itemObject.getInt("hot_type"));
            res.setIndex(itemObject.getInt("index"));
            res.setIsAiRecommend(itemObject.getInt("is_ai_recommend"));
            res.setIsHot(itemObject.getInt("is_hot"));
            res.setIsLastYearHotspot(itemObject.getInt("is_last_year_hotspot"));
            res.setIsNew(itemObject.getInt("is_new"));
            res.setRk(itemObject.getStr("rk"));
            res.setTitle(itemObject.getStr("title"));
            result.add(res);
        }
        return result;
    }

    /**
     * 解析趋势点列表
     *
     * @param items 上游趋势数组
     * @return 趋势点列表, 永不为 null
     */
    private List<ChanmamaTrendPointRes> parseTrendPoints(JSONArray items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<ChanmamaTrendPointRes> result = new ArrayList<>(items.size());
        for (Object item : items) {
            if (!(item instanceof JSONObject itemObject)) {
                continue;
            }
            ChanmamaTrendPointRes res = new ChanmamaTrendPointRes();
            res.setTimestamp(itemObject.getLong("timestamp"));
            res.setAwemeCount(itemObject.getLong("aweme_count"));
            result.add(res);
        }
        return result;
    }
}
