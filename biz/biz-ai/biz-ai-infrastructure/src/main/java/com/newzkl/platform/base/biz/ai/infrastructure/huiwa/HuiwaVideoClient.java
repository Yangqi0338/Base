package com.newzkl.platform.base.biz.ai.infrastructure.huiwa;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 绘蛙视频生成 HTTP 客户端(hutool 实现)
 *
 * <p>服务来自阿里云市场, 认证用 APPCODE; 响应以原始 JSON 字符串返回,
 * 协议字段解析由调用方 {@code AiVideoProviderApiImpl} 收敛</p>
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class HuiwaVideoClient {

    /**
     * 供应商网关默认地址
     * @ext Nacos platform.ai.video.transport.baseUrl 配置优先, 未配置时兜底
     */
    private static final String DEFAULT_BASE_URL = "https://aigenvideo.market.alicloudapi.com";

    /**
     * 供应商网关地址配置键
     */
    private static final String BASE_URL_KEY = "platform.ai.video.transport.baseUrl";

    /**
     * 连接与读取超时(毫秒)
     * @ext 沿用原 Forest 60 秒读超时口径, 覆盖供应商提交排队耗时
     */
    private static final int TIMEOUT_MILLIS = 60_000;

    /**
     * 凭证配置键
     */
    private static final String APP_CODE_KEY = "platform.ai.video.transport.appCode";

    /**
     * 流式发送块大小(字节)
     * @ext 计费接口防资损: 流式传输让请求体不可重放, 阻断 JDK HttpURLConnection 缓冲模式下对已送达 POST 的静默重发
     */
    private static final int CHUNK_SIZE = 4096;

    /**
     * Spring 环境配置
     * @ext 以精确键取 APPCODE, 与 Nacos 配置一字不差
     */
    private final Environment environment;

    /**
     * 提交视频生成任务
     *
     * @param nonce          防重放随机串
     * @param itemImages     商品图片列表
     * @param itemDescription 商品描述
     * @param ratio          视频比例
     * @param resolution     视频分辨率
     * @param duration       请求秒数
     * @param outputLanguage 输出语言
     * @param enableVoiceover 是否启用配音
     * @param enableSubtitle 是否启用字幕
     * @return 供应商提交响应 JSON 字符串
     */
    public String submitVideo(String nonce, String itemImages, String itemDescription, String ratio,
                              String resolution, String duration, String outputLanguage, String enableVoiceover,
                              String enableSubtitle) {
        Map<String, Object> form = new HashMap<>();
        form.put("itemImages", itemImages);
        form.put("itemDescription", itemDescription);
        form.put("ratio", ratio);
        form.put("resolution", resolution);
        form.put("duration", duration);
        form.put("outputLanguage", outputLanguage);
        form.put("enableVoiceover", enableVoiceover);
        form.put("enableSubtitle", enableSubtitle);
        return post("/aliyun/marketplace/api/gen_video", nonce, form);
    }

    /**
     * 查询视频生成结果
     *
     * @param nonce  防重放随机串
     * @param taskId 供应商任务号
     * @return 供应商结果响应 JSON 字符串
     */
    public String queryVideos(String nonce, String taskId) {
        Map<String, Object> form = new HashMap<>();
        form.put("taskId", taskId);
        return get("/aliyun/marketplace/api/query_videos", nonce, form);
    }

    /**
     * 发送表单 POST
     *
     * <p>计费接口, 不允许传输层重试: 流式发送使请求体不可重放, JDK 不会静默重发;
     * 关闭重定向跟随, 防 307 重定向原样重发已提交的表单</p>
     *
     * @param path  接口路径
     * @param nonce 防重放随机串
     * @param form  表单参数
     * @return 响应体字符串
     */
    private String post(String path, String nonce, Map<String, Object> form) {
        return execute(HttpRequest.post(baseUrl() + path)
                .header("Authorization", "APPCODE " + appCode())
                .header("X-Ca-Nonce", nonce)
                .form(form)
                .timeout(TIMEOUT_MILLIS)
                .setChunkedStreamingMode(CHUNK_SIZE)
                .setFollowRedirects(false));
    }

    /**
     * 发送 GET 查询
     *
     * @param path  接口路径
     * @param nonce 防重放随机串
     * @param form  查询参数
     * @return 响应体字符串
     */
    private String get(String path, String nonce, Map<String, Object> form) {
        return execute(HttpRequest.get(baseUrl() + path)
                .header("Authorization", "APPCODE " + appCode())
                .header("X-Ca-Nonce", nonce)
                .form(form)
                .timeout(TIMEOUT_MILLIS));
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
                        "绘蛙视频接口 HTTP " + response.getStatus() + ": " + StrUtil.brief(response.body(), 200));
            }
            String body = response.body();
            if (body == null || body.isBlank()) {
                throw new PlatformException(BaseErrorCode.REMOTE.getCode(), "绘蛙视频响应为空");
            }
            return body;
        }
    }

    /**
     * 读取绘蛙 APPCODE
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
