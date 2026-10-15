package com.newzkl.platform.base.biz.ai.infrastructure.huiwa;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 绘蛙生图 HTTP 客户端(hutool 实现)
 *
 * <p>服务来自阿里云市场, 认证用 APPCODE; 复杂字段(商品图列表)以 JSON 字符串承载,
 * 响应统一反序列化为 {@link HuiwaImageRes} 强类型模型</p>
 *
 * <p>协议口径: 文档 curl 示例为 x-www-form-urlencoded 且复杂字段为 JSON 字符串</p>
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class HuiwaImageClient {

    /**
     * 供应商网关默认地址
     * @ext Nacos platform.ai.huiwa.baseUrl 配置优先, 未配置时兜底
     */
    private static final String DEFAULT_BASE_URL = "https://genimage.market.alicloudapi.com";

    /**
     * 供应商网关地址配置键
     */
    private static final String BASE_URL_KEY = "platform.ai.huiwa.baseUrl";

    /**
     * 连接与读取超时(毫秒)
     * @ext 提交与查询均为快速应答, 10 秒足够覆盖网络抖动
     */
    private static final int TIMEOUT_MILLIS = 10_000;

    /**
     * 凭证配置键
     */
    private static final String APP_CODE_KEY = "platform.ai.huiwa.appCode";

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
     * 提交商品场景图任务
     *
     * @param nonce           防重放随机串
     * @param itemImages      商品图列表 JSON 字符串
     * @param itemDescription 商品描述
     * @param count           出图张数
     * @param ratio           生成图比例
     * @param resolution      生成图分辨率
     * @return 提交响应
     */
    public HuiwaImageRes.SubmitResponse submitSceneImage(String nonce, String itemImages, String itemDescription,
                                                         Integer count, String ratio, String resolution) {
        Map<String, Object> form = new HashMap<>();
        form.put("itemImages", itemImages);
        form.put("itemDescription", itemDescription);
        form.put("count", count);
        form.put("ratio", ratio);
        form.put("resolution", resolution);
        return post("/aliyun/marketplace/api/scene-image", nonce, form, HuiwaImageRes.SubmitResponse.class);
    }

    /**
     * 提交商品换背景任务
     *
     * <p>结果复用 {@link #queryImages} 查询; 接口路径以供应商文档为准(原文拼写为 replcae)</p>
     *
     * @param nonce      防重放随机串
     * @param itemImages 商品图列表 JSON 字符串(仅 1 张)
     * @param classifyId 商品类目编码
     * @param count      出图张数
     * @param scenes     背景参考图列表 JSON 字符串(仅 1 个, 参考图 ID/参考图 URL/文生背景提示词三选一)
     * @return 提交响应
     */
    public HuiwaImageRes.SubmitResponse submitItemReplaceBackground(String nonce, String itemImages, Integer classifyId,
                                                                    Integer count, String scenes) {
        Map<String, Object> form = new HashMap<>();
        form.put("itemImages", itemImages);
        form.put("classifyId", classifyId);
        form.put("count", count);
        form.put("scenes", scenes);
        return post("/aliyun/marketplace/api/item-replcae-background", nonce, form, HuiwaImageRes.SubmitResponse.class);
    }

    /**
     * 提交生成商品详情页任务（商详套图）
     *
     * @param nonce                      防重放随机串
     * @param itemImages                 商品图列表 JSON 字符串(1-5 张, 每项含原图 URL 与商品类目)
     * @param productFeatures            商品信息
     * @param taskQuality                生图质量档位(1 均衡, 2 效果更优)
     * @param detailPageImageTypeConfigs 出图类型配置列表 JSON 字符串(仅商详套图)
     * @param ratio                      生成图比例(可选, 空取供应商默认)
     * @return 提交响应
     */
    public HuiwaImageRes.SubmitResponse submitItemDetailPics(String nonce, String itemImages, String productFeatures,
                                                            Integer taskQuality, String detailPageImageTypeConfigs, String ratio) {
        Map<String, Object> form = new HashMap<>();
        form.put("itemImages", itemImages);
        form.put("productFeatures", productFeatures);
        form.put("taskQuality", taskQuality);
        form.put("detailPageImageTypeConfigs", detailPageImageTypeConfigs);
        form.put("ratio", ratio);
        return post("/aliyun/marketplace/api/item-detail-pics", nonce, form, HuiwaImageRes.SubmitResponse.class);
    }

    /**
     * 查询图片生成结果
     *
     * @param nonce  防重放随机串
     * @param taskId 供应商任务号
     * @return 查询响应
     */
    public HuiwaImageRes.QueryResponse queryImages(String nonce, Long taskId) {
        Map<String, Object> form = new HashMap<>();
        form.put("taskId", taskId);
        return get("/aliyun/marketplace/api/query-images", nonce, form, HuiwaImageRes.QueryResponse.class);
    }

    /**
     * 发送表单 POST 并反序列化响应
     *
     * <p>计费接口, 不允许传输层重试: 流式发送使请求体不可重放, JDK 不会静默重发;
     * 关闭重定向跟随, 防 307 重定向原样重发已提交的表单</p>
     *
     * @param path  接口路径
     * @param nonce 防重放随机串
     * @param form  表单参数
     * @param type  响应类型
     * @return 反序列化后的响应对象
     */
    private <T> T post(String path, String nonce, Map<String, Object> form, Class<T> type) {
        String body = execute(HttpRequest.post(baseUrl() + path)
                .header("Authorization", "APPCODE " + appCode())
                .header("X-Ca-Nonce", nonce)
                .form(form)
                .timeout(TIMEOUT_MILLIS)
                .setChunkedStreamingMode(CHUNK_SIZE)
                .setFollowRedirects(false));
        return parse(body, type);
    }

    /**
     * 发送 GET 查询并反序列化响应
     *
     * @param path  接口路径
     * @param nonce 防重放随机串
     * @param form  查询参数
     * @param type  响应类型
     * @return 反序列化后的响应对象
     */
    private <T> T get(String path, String nonce, Map<String, Object> form, Class<T> type) {
        String body = execute(HttpRequest.get(baseUrl() + path)
                .header("Authorization", "APPCODE " + appCode())
                .header("X-Ca-Nonce", nonce)
                .form(form)
                .timeout(TIMEOUT_MILLIS));
        return parse(body, type);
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
                        "绘蛙生图接口 HTTP " + response.getStatus() + ": " + StrUtil.brief(response.body(), 200));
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
            throw new PlatformException(BaseErrorCode.REMOTE.getCode(), "绘蛙生图响应为空");
        }
        return JSONUtil.toBean(body, type);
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
