package com.newzkl.platform.base.common.core.ai.spring;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.ai.gateway.AiImageGateway;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 千问图片生成网关（OpenAI 兼容图片端点）
 *
 * <p>文生图与单张图生图共用同一端点; 请求体固定 model/prompt[size]/n, 图生图追加 image,
 * 不主动传 prompt_extend_mode</p>
 *
 * @author KC
 */
@Slf4j
public class QwenImageGateway implements AiImageGateway {

    /**
     * OpenAI 兼容图片生成相对路径
     */
    private static final String PATH = "images/generations";

    /**
     * 供应商请求号响应头
     */
    private static final String HEADER_REQUEST_ID = "x-request-id";

    /**
     * 限流提示
     */
    private static final String MESSAGE_BUSY = "当前生成人数较多，请稍后重试";

    /**
     * 超时/结果未知提示
     */
    private static final String MESSAGE_TIMEOUT = "图片生成超时，结果未知";

    /**
     * 通用失败提示
     */
    private static final String MESSAGE_FAILED = "图片生成失败，请稍后重试";

    /**
     * 未返回图片提示
     * @ext 供应商判成功但无地址, 结果无法确认, 按不可返还处理
     */
    private static final String MESSAGE_EMPTY = "供应商未返回图片地址";

    private final RestClient restClient;
    private final String defaultModel;
    private final String defaultSize;

    /**
     * @param restClient   已配置 base-url 与读超时的客户端
     * @param defaultModel 默认模型名
     * @param defaultSize  默认出图尺寸
     */
    public QwenImageGateway(RestClient restClient, String defaultModel, String defaultSize) {
        this.restClient = restClient;
        this.defaultModel = defaultModel;
        this.defaultSize = defaultSize;
    }

    @Override
    public String generate(String prompt, String model, String size) {
        return call(prompt, null, model, size);
    }

    @Override
    public String edit(String prompt, String imageUrl, String model, String size) {
        return call(prompt, imageUrl, model, size);
    }

    /**
     * 调用图片供应商
     *
     * @param prompt   提示词
     * @param imageUrl 参考图 URL, 文生图为空
     * @param model    模型名, 为空回落默认
     * @param size     尺寸, 为空回落默认
     * @return 供应商图片 URL
     */
    private String call(String prompt, String imageUrl, String model, String size) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", StrUtil.blankToDefault(model, defaultModel));
        body.put("prompt", prompt);
        if (StrUtil.isNotBlank(imageUrl)) {
            body.put("image", imageUrl);
        }
        body.put("size", StrUtil.blankToDefault(size, defaultSize));
        body.put("n", 1);
        RawResponse response;
        try {
            response = restClient.post()
                    .uri(PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((request, clientResponse) -> new RawResponse(
                            clientResponse.getStatusCode().value(),
                            new String(clientResponse.getBody().readAllBytes(), StandardCharsets.UTF_8),
                            clientResponse.getHeaders().getFirst(HEADER_REQUEST_ID)));
        } catch (ResourceAccessException e) {
            log.warn("千问生图超时或传输异常: {}", e.getMessage());
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), MESSAGE_TIMEOUT);
        } catch (Exception e) {
            log.error("千问生图调用异常", e);
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), MESSAGE_FAILED);
        }
        log.info("千问生图响应: status={}, xRequestId={}", response.status(), response.requestId());
        return parse(response);
    }

    /**
     * 解析供应商响应
     *
     * @param response 原始响应
     * @return 图片 URL
     */
    private static String parse(RawResponse response) {
        int status = response.status();
        if (status == 429) {
            log.warn("千问生图限流: xRequestId={}", response.requestId());
            throw new BusinessException(BaseErrorCode.BUSY.getCode(), MESSAGE_BUSY);
        }
        if (status == 408 || status >= 500) {
            log.warn("千问生图结果未知: status={}, xRequestId={}, body={}",
                    status, response.requestId(), response.body());
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), MESSAGE_FAILED);
        }
        if (status >= 400) {
            log.warn("千问生图明确拒绝: status={}, xRequestId={}, body={}",
                    status, response.requestId(), response.body());
            throw new BusinessException(BaseErrorCode.CUSTOM.getCode(), MESSAGE_FAILED);
        }
        try {
            JSONObject json = JSONUtil.parseObj(response.body());
            JSONArray data = json.getJSONArray("data");
            String url = data == null || data.isEmpty() ? null : data.getJSONObject(0).getStr("url");
            if (StrUtil.isBlank(url)) {
                log.warn("千问生图未返回图片地址: xRequestId={}, body={}", response.requestId(), response.body());
                throw new PlatformException(BaseErrorCode.SERVER.getCode(), MESSAGE_EMPTY);
            }
            return url;
        } catch (PlatformException | BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("千问生图响应解析失败: xRequestId={}, {}", response.requestId(), e.getMessage());
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), MESSAGE_EMPTY);
        }
    }

    /**
     * 供应商原始响应
     *
     * @param status     HTTP 状态码
     * @param body       响应体
     * @param requestId  供应商请求号
     */
    private record RawResponse(int status, String body, String requestId) {
    }
}
