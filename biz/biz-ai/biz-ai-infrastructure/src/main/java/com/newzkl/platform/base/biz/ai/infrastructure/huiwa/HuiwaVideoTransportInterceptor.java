package com.newzkl.platform.base.biz.ai.infrastructure.huiwa;

import com.dtflys.forest.http.ForestRequest;
import com.dtflys.forest.interceptor.Interceptor;
import okhttp3.OkHttpClient;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 绘蛙视频单次提交保护
 */
@Component
public class HuiwaVideoTransportInterceptor implements Interceptor<String> {
    /**
     * 视频请求传输客户端
     */
    private final OkHttpClient client = new OkHttpClient.Builder()
            .retryOnConnectionFailure(false).followRedirects(false).followSslRedirects(false)
            .connectTimeout(15, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS).callTimeout(90, TimeUnit.SECONDS).build();

    @Override
    public boolean beforeExecute(ForestRequest request) {
        request.setCacheBackendClient(false);
        request.setBackendClient(client);
        request.setMaxRetryCount(0);
        return true;
    }
}
