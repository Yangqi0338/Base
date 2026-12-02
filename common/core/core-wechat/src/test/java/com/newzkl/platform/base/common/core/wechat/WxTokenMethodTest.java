package com.newzkl.platform.base.common.core.wechat;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/**
 * 微信 stable_token 统一获取测试
 *
 * <p>静态 mock RedisUtil 与 hutool HttpRequest, 不连 Redis、不调微信</p>
 *
 * @author KC
 */
@DisplayName("微信 stable_token 统一获取")
class WxTokenMethodTest {

    /** 测试 appid */
    private static final String APP_ID = "wx_test_appid";
    /** 测试 secret */
    private static final String SECRET = "test_secret";
    /** 缓存键 */
    private static final String KEY = RedisEnum.Key.WX_ACCESS_TOKEN.getCode(APP_ID);

    private MockedStatic<RedisUtil> redisMock;
    private MockedStatic<HttpRequest> httpMock;

    @AfterEach
    void tearDown() {
        if (redisMock != null) {
            redisMock.close();
        }
        if (httpMock != null) {
            httpMock.close();
        }
    }

    @Test
    @DisplayName("缓存命中且非强刷时直接返回缓存, 不调微信")
    void shouldReturnCachedToken() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(KEY)).thenReturn("cached-token");
        httpMock = mockStatic(HttpRequest.class);

        assertEquals("cached-token", WxTokenMethod.accessToken(APP_ID, SECRET, false));
        httpMock.verify(() -> HttpRequest.post(anyString()), never());
    }

    @Test
    @DisplayName("未命中时调 stable_token 并按 expires_in-300 秒写缓存")
    void shouldFetchAndCacheToken() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(KEY)).thenReturn(null);
        stubHttp("{\"access_token\":\"new-token\",\"expires_in\":7200}");

        assertEquals("new-token", WxTokenMethod.accessToken(APP_ID, SECRET, false));
        redisMock.verify(() -> RedisUtil.set(KEY, "new-token", 6900L, TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("强刷时跳过缓存")
    void forceRefreshShouldSkipCache() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(KEY)).thenReturn("cached-token");
        stubHttp("{\"access_token\":\"fresh-token\",\"expires_in\":7200}");

        assertEquals("fresh-token", WxTokenMethod.accessToken(APP_ID, SECRET, true));
    }

    @Test
    @DisplayName("微信返回 errcode 非 0 时抛业务异常")
    void shouldThrowOnErrcode() {
        redisMock = mockStatic(RedisUtil.class);
        redisMock.when(() -> RedisUtil.get(KEY)).thenReturn(null);
        stubHttp("{\"errcode\":40013,\"errmsg\":\"invalid appid\"}");

        assertThrows(BusinessException.class, () -> WxTokenMethod.accessToken(APP_ID, SECRET, false));
    }

    @Test
    @DisplayName("appid 或 secret 为空时抛业务异常")
    void shouldThrowOnBlankCredential() {
        assertThrows(BusinessException.class, () -> WxTokenMethod.accessToken(" ", SECRET, false));
        assertThrows(BusinessException.class, () -> WxTokenMethod.accessToken(APP_ID, null, false));
    }

    private void stubHttp(String body) {
        HttpRequest request = mock(HttpRequest.class, Answers.RETURNS_SELF);
        HttpResponse response = mock(HttpResponse.class);
        when(request.execute()).thenReturn(response);
        when(response.body()).thenReturn(body);
        httpMock = mockStatic(HttpRequest.class);
        httpMock.when(() -> HttpRequest.post(WxTokenMethod.STABLE_TOKEN_URL)).thenReturn(request);
    }
}
