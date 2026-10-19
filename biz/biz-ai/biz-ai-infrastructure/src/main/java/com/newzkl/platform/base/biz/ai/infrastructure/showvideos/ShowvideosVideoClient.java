package com.newzkl.platform.base.biz.ai.infrastructure.showvideos;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 电商展示视频 HTTP 客户端(hutool 实现)
 *
 * <p>服务来自阿里云市场, 认证用 APPCODE; 图生广告片按分辨率分两个提交端点,
 * 查询走统一端点, 提交与查询均为 JSON POST, 响应反序列化为 {@link ShowvideosVideoRes} 强类型模型</p>
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class ShowvideosVideoClient {

    /**
     * 供应商网关默认地址
     * @ext Nacos platform.ai.video.transport.baseUrl 配置优先, 未配置时兜底
     */
    private static final String DEFAULT_BASE_URL = "https://showvideos.market.alicloudapi.com";

    /**
     * 供应商网关地址配置键
     */
    private static final String BASE_URL_KEY = "platform.ai.video.transport.baseUrl";

    /**
     * 凭证配置键
     */
    private static final String APP_CODE_KEY = "platform.ai.video.transport.appCode";

    /**
     * 连接与读取超时(毫秒)
     * @ext 提交与查询均为快速应答, 30 秒覆盖网络抖动
     */
    private static final int TIMEOUT_MILLIS = 30_000;

    /**
     * 流式发送块大小(字节)
     * @ext 计费接口防资损: 流式传输让请求体不可重放, 阻断 JDK HttpURLConnection 缓冲模式下对已送达 POST 的静默重发
     */
    private static final int CHUNK_SIZE = 4096;

    /**
     * 接口路径前缀
     */
    private static final String PATH_PREFIX = "/maigc/api/starlink/video/";

    /**
     * 720P 广告片提交路径
     */
    public static final String PATH_AD_720P_SUBMIT = "imageAd720p/submit";

    /**
     * 1080P 广告片提交路径
     */
    public static final String PATH_AD_1080P_SUBMIT = "imageAd1080p/submit";

    /**
     * 任务查询路径
     */
    public static final String PATH_QUERY = "query";

    /**
     * Spring 环境配置
     * @ext 以精确键取 APPCODE, 与 Nacos 配置一字不差
     */
    private final Environment environment;

    /**
     * 提交广告片生成任务
     *
     * @param path 提交端点路径, 取本类 PATH_AD_* 常量
     * @param body 请求参数
     * @return 提交响应
     */
    public ShowvideosVideoRes.SubmitResponse submitAd(String path, Map<String, Object> body) {
        return parse(post(path, body), ShowvideosVideoRes.SubmitResponse.class);
    }

    /**
     * 查询任务结果, 可轮询, genStatus 为 success 代表生成完成
     *
     * @param genId 任务 id
     * @return 查询响应
     */
    public ShowvideosVideoRes.QueryResponse query(Long genId) {
        return parse(post(PATH_QUERY, Map.of("genId", genId)), ShowvideosVideoRes.QueryResponse.class);
    }

    /**
     * 发送 JSON POST
     *
     * <p>计费接口, 不允许传输层重试: 流式发送使请求体不可重放, JDK 不会静默重发;
     * 关闭重定向跟随, 防 307 重定向原样重发已提交的请求体</p>
     *
     * @param path 接口路径
     * @param body 请求参数
     * @return 响应体字符串
     */
    private String post(String path, Map<String, Object> body) {
        return execute(HttpRequest.post(baseUrl() + PATH_PREFIX + path)
                .header("Authorization", "APPCODE " + appCode())
                .body(JSONUtil.toJsonStr(body))
                .timeout(TIMEOUT_MILLIS)
                .setChunkedStreamingMode(CHUNK_SIZE)
                .setFollowRedirects(false));
    }

    /**
     * 执行请求并校验 HTTP 状态
     *
     * @param request 已组装的请求
     * @return 响应体字符串
     */
    private String execute(HttpRequest request) {
        try (HttpResponse response = request.execute()) {
            if (!response.isOk()) {
                throw new PlatformException(BaseErrorCode.REMOTE.getCode(),
                        "视频生成接口 HTTP " + response.getStatus() + ": " + StrUtil.brief(response.body(), 200));
            }
            return response.body();
        }
    }

    /**
     * 反序列化响应体
     *
     * @param body 响应体字符串
     * @param type 目标类型
     * @return 反序列化后的对象
     */
    private <T> T parse(String body, Class<T> type) {
        if (body == null || body.isBlank()) {
            throw new PlatformException(BaseErrorCode.REMOTE.getCode(), "视频生成响应为空");
        }
        return JSONUtil.toBean(body, type);
    }

    /**
     * 读取 APPCODE
     *
     * @return APPCODE, 未配置返回空串由供应商拒绝(401)以提示凭证缺失
     */
    private String appCode() {
        String appCode = environment.getProperty(APP_CODE_KEY);
        return appCode == null ? "" : appCode;
    }

    /**
     * 读取供应商网关地址
     *
     * @return 网关地址, 未配置返回默认地址
     */
    private String baseUrl() {
        return StrUtil.blankToDefault(environment.getProperty(BASE_URL_KEY), DEFAULT_BASE_URL);
    }
}
