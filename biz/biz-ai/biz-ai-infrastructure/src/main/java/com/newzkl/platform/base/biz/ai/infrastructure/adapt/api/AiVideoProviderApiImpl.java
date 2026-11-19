package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoProviderApi;
import com.newzkl.platform.base.biz.ai.infrastructure.showvideos.ShowvideosVideoClient;
import com.newzkl.platform.base.biz.ai.infrastructure.showvideos.ShowvideosVideoRes;
import com.newzkl.platform.base.biz.ai.infrastructure.showvideos.VideoQueueFullException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoProviderResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoSubmitCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 电商展示视频调用实现
 *
 * <p>提交前把首帧广告图转存到供应商可访问的阿里云 OSS; 按分辨率路由 720P/1080P 提交端点,
 * 供应商以 genId 为任务号, 查询状态以 genStatus 字符串表达, 在本通道归一为域内状态</p>
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class AiVideoProviderApiImpl implements AiVideoProviderApi {

    /**
     * 失败原因最大长度
     * @ext 与任务失败原因列长度一致, 超长按首尾保留截断
     */
    private static final int FAIL_REASON_MAX_LENGTH = 500;

    /**
     * 电商展示视频客户端
     */
    private final ShowvideosVideoClient showvideosVideoClient;

    /**
     * AI 图片存储端口
     * @ext 首帧图转存
     */
    private final AiImageStorageApi storageApi;

    @Override
    public AiVideoProviderResultDTO submitOnce(AiVideoSubmitCommand command) {
        String ossUrl;
        try {
            ossUrl = storageApi.transferToAliyunOss(command.getImageUrl());
        } catch (RuntimeException e) {
            // 前置转存失败即本地失败, 未触达供应商, 明确拒绝走返还
            return rejected("IMAGE_OSS_TRANSFER_FAILED");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("image_url", ossUrl);
        if (StrUtil.isNotBlank(command.getPrompt())) {
            body.put("prompt", command.getPrompt());
        }
        body.put("language", command.getLanguage());
        body.put("area", command.getArea());
        body.put("ratio", command.getRatio());
        try {
            return decodeSubmit(showvideosVideoClient.submitAd(submitPath(command.getResolution()), body));
        } catch (VideoQueueFullException e) {
            return retryable();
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
        ShowvideosVideoRes.QueryResponse response = showvideosVideoClient.query(providerTaskId);
        AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
        result.setProviderTaskId(response.getGenId());
        result.setStatus(mapStatus(response.getGenStatus()));
        result.setErrorCode(result.getStatus() == AiEnum.VideoDrawStatus.FAILED ? failReason(response) : null);
        result.setAccepted(true);
        result.setRejected(false);
        if (result.getStatus() == AiEnum.VideoDrawStatus.SUCCESS
                && response.getData() != null && response.getData().getVideoUrl() != null) {
            AiVideoResultDTO video = new AiVideoResultDTO();
            video.setProviderVideoUrl(response.getData().getVideoUrl());
            result.setResults(List.of(video));
        } else {
            result.setResults(List.of());
        }
        return result;
    }

    /**
     * 按分辨率路由提交端点
     *
     * @param resolution 视频分辨率
     * @return 提交端点路径
     */
    private String submitPath(String resolution) {
        return "1080".equals(resolution)
                ? ShowvideosVideoClient.PATH_AD_1080P_SUBMIT : ShowvideosVideoClient.PATH_AD_720P_SUBMIT;
    }

    /**
     * 解析提交响应
     *
     * @param response 提交响应
     * @return 受理结果
     */
    private AiVideoProviderResultDTO decodeSubmit(ShowvideosVideoRes.SubmitResponse response) {
        AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
        if (response.getCode() != null && response.getCode() == 200
                && response.getData() != null && response.getData().getGenId() != null) {
            result.setAccepted(true);
            result.setRejected(false);
            result.setProviderTaskId(response.getData().getGenId());
        } else {
            result.setAccepted(false);
            result.setRejected(true);
            result.setErrorCode(response.getMessage());
        }
        result.setResults(List.of());
        return result;
    }

    /**
     * 提取供应商失败原因
     *
     * <p>供应商判失败时顶层 message 仍是 success, 真实原因在 data 的 message 与 type 内;
     * 都取不到时返回 null, 由上层以状态文案兜底</p>
     *
     * @param response 查询响应
     * @return 失败原因, 截断到任务失败原因列上限
     */
    private String failReason(ShowvideosVideoRes.QueryResponse response) {
        ShowvideosVideoRes.QueryData data = response.getData();
        String detail = data == null ? null : data.getMessage();
        if (StrUtil.isBlank(detail)) {
            detail = data == null ? null : data.getType();
        }
        return StrUtil.isBlank(detail) ? null : StrUtil.brief(detail, FAIL_REASON_MAX_LENGTH);
    }

    /**
     * 归一供应商任务状态
     *
     * @param genStatus 供应商状态字符串
     * @return 域内任务状态
     */
    private AiEnum.VideoDrawStatus mapStatus(String genStatus) {
        if ("success".equalsIgnoreCase(genStatus)) {
            return AiEnum.VideoDrawStatus.SUCCESS;
        }
        if ("failed".equalsIgnoreCase(genStatus)) {
            return AiEnum.VideoDrawStatus.FAILED;
        }
        return AiEnum.VideoDrawStatus.GENERATING;
    }

    /**
     * 组装可稍后重试的临时拒绝结果
     *
     * @return 可重试结果
     */
    private AiVideoProviderResultDTO retryable() {
        AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
        result.setAccepted(false);
        result.setRejected(false);
        result.setRetryable(true);
        result.setErrorCode("QUEUE_FULL");
        result.setResults(List.of());
        return result;
    }

    /**
     * 组装明确拒绝结果
     *
     * @param errorCode 失败原因码
     * @return 拒绝结果
     */
    private AiVideoProviderResultDTO rejected(String errorCode) {
        AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
        result.setAccepted(false);
        result.setRejected(true);
        result.setErrorCode(errorCode);
        result.setResults(List.of());
        return result;
    }
}
