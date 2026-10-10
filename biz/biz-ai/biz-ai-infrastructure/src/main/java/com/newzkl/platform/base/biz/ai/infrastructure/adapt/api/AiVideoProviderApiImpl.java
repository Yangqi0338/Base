package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.dtflys.forest.http.ForestResponse;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoProviderApi;
import com.newzkl.platform.base.biz.ai.infrastructure.config.AiVideoTransportProperties;
import com.newzkl.platform.base.biz.ai.infrastructure.huiwa.HuiwaVideoClient;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoProviderResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoSubmitCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 绘蛙视频调用实现
 */
@Component
@RequiredArgsConstructor
public class AiVideoProviderApiImpl implements AiVideoProviderApi {
    private final HuiwaVideoClient huiwaVideoClient;

    @Override
    public AiVideoProviderResultDTO submitOnce(AiVideoSubmitCommand command) {
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("itemImages", JSONUtil.toJsonStr(command.getImageUrls().stream()
                .map(url -> Map.of("originalImageUrl", url)).toList()));
        parameters.put("itemDescription", command.getItemDescription());
        parameters.put("ratio", command.getRatio());
        parameters.put("resolution", command.getResolution());
        parameters.put("duration", String.valueOf(command.getDuration()));
        parameters.put("outputLanguage", "zh");
        parameters.put("enableVoiceover", String.valueOf(command.getEnableVoiceover()));
        parameters.put("enableSubtitle", String.valueOf(command.getEnableSubtitle()));
        try {
            return decode(exchange(true, parameters), true);
        } catch (RuntimeException e) {
            AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
            result.setAccepted(false);
            result.setRejected(false);
            result.setErrorCode("SUBMIT_ACCEPTANCE_UNKNOWN");
            return result;
        }
    }

    @Override
    public AiVideoProviderResultDTO query(Long providerTaskId) {
        return decode(exchange(false, Map.of("taskId", String.valueOf(providerTaskId))), false);
    }

    /**
     * 发送供应商请求
     * @param submit 是否生成提交
     * @param parameters 协议参数
     * @return 原始响应
     */
    protected String exchange(boolean submit, Map<String, String> parameters) {
        String baseUrl = AiVideoTransportProperties.baseUrl;
        String appCode = AiVideoTransportProperties.appCode;
        if (appCode == null || appCode.isBlank() || !baseUrl.startsWith("https://")) {
            throw new IllegalStateException("视频供应商配置不可用");
        }
        String nonce = UUID.randomUUID().toString();
        ForestResponse<String> response = submit
                ? huiwaVideoClient.submitVideo(nonce, value(parameters, "itemImages"),
                        value(parameters, "itemDescription"), value(parameters, "ratio"),
                        value(parameters, "resolution"), value(parameters, "duration"),
                        value(parameters, "outputLanguage"), value(parameters, "enableVoiceover"),
                        value(parameters, "enableSubtitle"))
                : huiwaVideoClient.queryVideos(nonce, parameters.get("taskId"));
        try {
            if (response == null || !response.isSuccess() || response.getContent() == null) {
                throw new IllegalStateException("供应商响应不可判定");
            }
            return response.getContent();
        } finally {
            if (response != null) { response.close(); }
        }
    }

    private String value(Map<String, String> parameters, String name) {
        String value = parameters.get(name);
        return value == null ? "" : value;
    }

    private AiVideoProviderResultDTO decode(String body, boolean submit) {
        JSONObject json = JSONUtil.parseObj(body);
        AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
        result.setProviderTaskId(json.getLong("taskId"));
        result.setTraceId(json.getStr("traceId"));
        result.setStatusValue(json.getInt("statusValue"));
        result.setErrorCode(json.getStr("errorCode"));
        result.setAccepted(Boolean.TRUE.equals(json.getBool("success")) && result.getProviderTaskId() != null);
        result.setRejected(submit && Boolean.FALSE.equals(json.getBool("success"))
                && result.getProviderTaskId() == null
                && "AIGC_NVWA_PARAM_INVALID_COMMON".equals(result.getErrorCode()));
        if (json.getJSONArray("videoInfos") != null) {
            List<AiVideoResultDTO> videos = new ArrayList<>();
            for (Object value : json.getJSONArray("videoInfos")) {
                JSONObject video = JSONUtil.parseObj(value);
                AiVideoResultDTO item = new AiVideoResultDTO();
                item.setProviderVideoUrl(video.getStr("videoUrl"));
                item.setProviderCoverUrl(video.getStr("coverUrl"));
                item.setDuration(video.getLong("duration"));
                videos.add(item);
            }
            result.setResults(videos);
        } else {
            result.setResults(List.of());
        }
        return result;
    }
}
