package com.newzkl.platform.base.biz.ai.infrastructure.productimg;

import cn.hutool.core.net.url.UrlBuilder;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 电商策略图像生成 HTTP 客户端(hutool 实现)
 *
 * <p>服务来自阿里云市场, 认证用 APPCODE; 四场景提交与查询均为 JSON POST,
 * 网关地址与凭证统一由平台 AI 配置承载, 可在 Nacos 热更新;
 * 响应统一反序列化为 {@link ProductimgImageRes} 强类型模型</p>
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class ProductimgImageClient {

    /**
     * 连接与读取超时(毫秒)
     * @ext 提交与查询均为快速应答, 10 秒足够覆盖网络抖动
     */
    private static final int TIMEOUT_MILLIS = 10_000;

    /**
     * 流式发送块大小(字节)
     * @ext 计费接口防资损: 流式传输让请求体不可重放, 阻断 JDK HttpURLConnection 缓冲模式下对已送达 POST 的静默重发
     */
    private static final int CHUNK_SIZE = 4096;

    /**
     * 接口路径前缀
     */
    private static final String PATH_PREFIX = "/maigc/api/starlink/product/";

    /**
     * 白底图（商品图文广告图）场景路径
     */
    public static final String PATH_IMAGE_TEXT_AD = "imageTextAd";

    /**
     * 场景图（营销广告套图）场景路径
     */
    public static final String PATH_MARKETING_AD_SET = "marketingAdSet";

    /**
     * 商品主图套图场景路径
     */
    public static final String PATH_MAIN_IMAGE_SET = "mainImageSet";

    /**
     * 商品详情页套图场景路径
     */
    public static final String PATH_DETAIL_PAGE_SET = "detailPageSet";

    /**
     * 任务查询路径
     * @ext 四场景共用一个查询端点, 与提交端点按场景区分不同
     */
    public static final String PATH_QUERY = "query";

    /**
     * 平台 AI 配置
     * @ext 网关地址与 APPCODE 统一由 AiProperties 承载, 可在 Nacos 热更新
     */
    private final AiProperties aiProperties;

    /**
     * 提交白底图（商品图文广告图）任务
     *
     * @param prompt   广告文案(画面中文案、风格、色调及场景)
     * @param imageUrl 商品图地址
     * @param width    生成图宽度(像素)
     * @param height   生成图高度(像素)
     * @return 任务 id
     */
    public Long submitImageTextAd(String prompt, String imageUrl, int width, int height) {
        Map<String, Object> body = new HashMap<>();
        body.put("prompt", prompt);
        body.put("image_url", imageUrl);
        body.put("width", width);
        body.put("height", height);
        return submit(PATH_IMAGE_TEXT_AD, body);
    }

    /**
     * 提交场景图（营销广告套图）任务
     *
     * @param userPrompt 用户意图(商品卖点及文案信息)
     * @param imageUrl   商品图地址
     * @param width      生成图宽度(像素)
     * @param height     生成图高度(像素)
     * @param len        套图生图数量
     * @param people     是否使用人群策略指导生成, 空取场景配置默认
     * @return 任务 id
     */
    public Long submitMarketingAdSet(String userPrompt, String imageUrl, int width, int height, int len, Boolean people) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_prompt", userPrompt);
        body.put("image_url", imageUrl);
        body.put("width", width);
        body.put("height", height);
        body.put("len", len);
        body.put("people", people);
        return submit(PATH_MARKETING_AD_SET, body);
    }

    /**
     * 提交商品主图套图任务
     *
     * @param images     同 SKU 商品图地址列表(1~5 张, 按上传顺序)
     * @param formatMode 生成画幅(1:1 或 3:4, 空取场景配置默认)
     * @param userInput  补充生成要求(商品名、类目、品牌名等)
     * @return 任务 id
     */
    public Long submitMainImageSet(List<String> images, String formatMode, String userInput) {
        Map<String, Object> body = new HashMap<>();
        body.put("images", images);
        body.put("format_mode", formatMode);
        body.put("user_input", userInput);
        return submit(PATH_MAIN_IMAGE_SET, body);
    }

    /**
     * 提交商品详情页套图任务
     *
     * @param image   产品白底图地址
     * @param prompt  内容要求描述
     * @return 任务 id
     */
    public Long submitDetailPageSet(String image, String prompt) {
        Map<String, Object> body = new HashMap<>();
        body.put("image", image);
        body.put("prompt", prompt);
        return submit(PATH_DETAIL_PAGE_SET, body);
    }

    /**
     * 查询任务结果, 可轮询, genStatus 为 success 代表生成完成
     *
     * <p>四场景共用一个查询端点, `data` 内字段随场景不同, 由调用方按场景归一;
     * 查询为 GET, genId 显式拼进查询串(不依赖 hutool 对 GET 表单参数的转换行为)</p>
     *
     * @param genId 任务 id
     * @return 查询响应
     */
    public ProductimgImageRes.QueryResponse query(Long genId) {
        String url = UrlBuilder.ofHttp(aiProperties.getProductimgBaseUrl() + PATH_PREFIX + PATH_QUERY)
                .addQuery("genId", genId)
                .build();
        String responseBody = execute(HttpRequest.get(url)
                .header("Authorization", "APPCODE " + appCode())
                .timeout(TIMEOUT_MILLIS)
                .setFollowRedirects(false));
        ProductimgImageRes.QueryResponse response = parse(responseBody, ProductimgImageRes.QueryResponse.class);
        if (response.getGenStatus() == null && response.getData() == null) {
            // 响应结构与文档不符(网关拦截、路由错误等): 带出原文便于定位
            throw new PlatformException(BaseErrorCode.REMOTE.getCode(),
                    "图像生成查询响应异常: " + StrUtil.brief(responseBody, 200));
        }
        return response;
    }

    /**
     * 发送提交请求并提取任务 id
     *
     * <p>计费接口, 不允许传输层重试: 流式发送使请求体不可重放, JDK 不会静默重发;
     * 关闭重定向跟随, 防 307 重定向原样重发已提交的表单</p>
     *
     * @param scenePath 场景路径
     * @param body      请求参数
     * @return 任务 id
     */
    private Long submit(String scenePath, Map<String, Object> body) {
        String responseBody = execute(HttpRequest.post(aiProperties.getProductimgBaseUrl() + PATH_PREFIX + scenePath + "/submit")
                .header("Authorization", "APPCODE " + appCode())
                .body(JSONUtil.toJsonStr(body))
                .timeout(TIMEOUT_MILLIS)
                .setChunkedStreamingMode(CHUNK_SIZE)
                .setFollowRedirects(false));
        ProductimgImageRes.SubmitResponse response = parse(responseBody, ProductimgImageRes.SubmitResponse.class);
        if (response.getCode() == null || response.getCode() != 200
                || response.getData() == null || response.getData().getGenId() == null) {
            throw new PlatformException(BaseErrorCode.REMOTE.getCode(),
                    "图像生成任务提交失败: " + StrUtil.brief(responseBody, 200));
        }
        return response.getData().getGenId();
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
                        "图像生成接口 HTTP " + response.getStatus() + ": " + StrUtil.brief(response.body(), 200));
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
            throw new PlatformException(BaseErrorCode.REMOTE.getCode(), "图像生成响应为空");
        }
        return JSONUtil.toBean(body, type);
    }

    /**
     * 读取图像生成 APPCODE
     *
     * @return APPCODE, 未配置返回空串由供应商拒绝(401)以提示凭证缺失
     */
    private String appCode() {
        String appCode = aiProperties.getProductimgAppCode();
        return appCode == null ? "" : appCode;
    }
}
