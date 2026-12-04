package com.newzkl.platform.base.common.core.wechat;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.wechat.res.WxSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/**
 * 微信 API 静态门面测试
 *
 * <p>静态 mock RedisUtil 与 hutool HttpRequest，不连 Redis、不调微信。
 * 测前将 {@link WxProperties} 静态字段设为测试值，测后复原。</p>
 *
 * @author KC
 */
@DisplayName("微信 API 静态门面")
class WxMethodTest {

    private static final String APP_ID = "wx_test_appid";
    private static final String SECRET = "test_secret";
    private static final String KEY = RedisEnum.Key.WX_ACCESS_TOKEN.getCode(APP_ID);

    private MockedStatic<RedisUtil> redisMock;
    private MockedStatic<HttpRequest> httpMock;

    @BeforeEach
    void setUp() {
        WxProperties.appId = APP_ID;
        WxProperties.secret = SECRET;
    }

    @AfterEach
    void tearDown() {
        if (redisMock != null) {
            redisMock.close();
        }
        if (httpMock != null) {
            httpMock.close();
        }
        WxProperties.appId = null;
        WxProperties.secret = null;
    }

    // ── accessToken ────────────────────────────────────────────────────────

    @Test
    @DisplayName("缓存命中且非强刷时直接返回缓存, 不调微信")
    void shouldReturnCachedToken() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(KEY)).thenReturn("cached-token");
        httpMock = mockStatic(HttpRequest.class);

        assertEquals("cached-token", WxMethod.accessToken(false));
        httpMock.verify(() -> HttpRequest.post(anyString()), never());
    }

    @Test
    @DisplayName("未命中时调 stable_token 并按 expires_in-300 秒写缓存")
    void shouldFetchAndCacheToken() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(KEY)).thenReturn(null);
        stubTokenHttp("{\"access_token\":\"new-token\",\"expires_in\":7200}");

        assertEquals("new-token", WxMethod.accessToken(false));
        redisMock.verify(() -> RedisUtil.set(KEY, "new-token", 6900L, TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("强刷时跳过缓存")
    void forceRefreshShouldSkipCache() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(KEY)).thenReturn("cached-token");
        stubTokenHttp("{\"access_token\":\"fresh-token\",\"expires_in\":7200}");

        assertEquals("fresh-token", WxMethod.accessToken(true));
    }

    @Test
    @DisplayName("微信返回 errcode 非 0 时抛业务异常")
    void shouldThrowOnErrcode() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(KEY)).thenReturn(null);
        stubTokenHttp("{\"errcode\":40013,\"errmsg\":\"invalid appid\"}");

        assertThrows(BusinessException.class, () -> WxMethod.accessToken(false));
    }

    @Test
    @DisplayName("appid 或 secret 为空时抛业务异常")
    void shouldThrowOnBlankCredential() {
        WxProperties.appId = " ";
        assertThrows(BusinessException.class, () -> WxMethod.accessToken(false));

        WxProperties.appId = APP_ID;
        WxProperties.secret = null;
        assertThrows(BusinessException.class, () -> WxMethod.accessToken(false));
    }

    // ── code2Session ───────────────────────────────────────────────────────

    @Test
    @DisplayName("code2Session 返回 openId")
    void shouldReturnSessionOnCode2Session() {
        httpMock = mockStatic(HttpRequest.class);
        HttpRequest req = mock(HttpRequest.class, Answers.RETURNS_SELF);
        HttpResponse resp = mock(HttpResponse.class);
        when(req.execute()).thenReturn(resp);
        when(resp.body()).thenReturn("{\"openid\":\"o123\",\"unionid\":\"u456\"}");
        httpMock.when(() -> HttpRequest.get(anyString())).thenReturn(req);

        WxSession session = WxMethod.code2Session("code_abc");
        assertEquals("o123", session.openId());
        assertEquals("u456", session.unionId());
    }

    @Test
    @DisplayName("code2Session 微信返回 errcode 时抛业务异常")
    void shouldThrowWhenCode2SessionFails() {
        httpMock = mockStatic(HttpRequest.class);
        HttpRequest req = mock(HttpRequest.class, Answers.RETURNS_SELF);
        HttpResponse resp = mock(HttpResponse.class);
        when(req.execute()).thenReturn(resp);
        when(resp.body()).thenReturn("{\"errcode\":40029,\"errmsg\":\"invalid code\"}");
        httpMock.when(() -> HttpRequest.get(anyString())).thenReturn(req);

        assertThrows(BusinessException.class, () -> WxMethod.code2Session("bad_code"));
    }

    // ─────────────────────────────────────────────────────────────────────────

    private void stubTokenHttp(String body) {
        HttpRequest request = mock(HttpRequest.class, Answers.RETURNS_SELF);
        HttpResponse response = mock(HttpResponse.class);
        when(request.execute()).thenReturn(response);
        when(response.body()).thenReturn(body);
        httpMock = mockStatic(HttpRequest.class);
        httpMock.when(() -> HttpRequest.post(WxMethod.STABLE_TOKEN_URL)).thenReturn(request);
    }
}
