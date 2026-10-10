package com.newzkl.platform.base.biz.ai.infrastructure.fengniao;

import com.newzkl.platform.base.biz.ai.domain.fengniao.FengniaoGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 蜂鸟 AI 网关实现（委托 Forest 接口，零 RestClient / 零 Map）
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FengniaoGatewayImpl implements FengniaoGateway {

    private final FengniaoApi api;

    @Override
    public String generateImage(String prompt, String ratio, String model) {
        log.info("蜂鸟 AI 生图: prompt={}, ratio={}, model={}", prompt, ratio, model);
        var res = api.imageGenerate(new FengniaoReq.ImageGenerate(prompt, ratio != null ? ratio : "1:1", model != null ? model : "tpro-1k"));
        return extractImageUrl(res, "generate");
    }

    @Override
    public String transformImage(String imageUrl, String prompt, String ratio) {
        log.info("蜂鸟 AI 改图: imageUrl={}, prompt={}", imageUrl, prompt);
        var res = api.imageTransform(new FengniaoReq.ImageTransform(imageUrl, prompt, ratio != null ? ratio : "original"));
        return extractImageUrl(res, "transform");
    }

    @Override
    public String cutoutImage(String imageUrl) {
        log.info("蜂鸟 AI 抠图: imageUrl={}", imageUrl);
        var res = api.imageCutout(new FengniaoReq.ImageCutout(imageUrl));
        return extractImageUrl(res, "cutout");
    }

    @Override
    public String enhanceImage(String imageUrl, String resolution) {
        log.info("蜂鸟 AI 高清增强: imageUrl={}, resolution={}", imageUrl, resolution);
        var res = api.imageEnhance(new FengniaoReq.ImageEnhance(imageUrl, resolution != null ? resolution : "2k"));
        return extractImageUrl(res, "enhance");
    }

    @Override
    public String createVideoTranslate(String videoUrl, String sourceLang, String targetLang) {
        log.info("蜂鸟 AI 视频翻译: videoUrl={}, {}→{}", videoUrl, sourceLang, targetLang);
        var res = api.videoTranslateCreate(new FengniaoReq.VideoTranslateCreate(videoUrl, sourceLang, targetLang));
        return res != null && res.getData() != null ? res.getData().getTaskId() : null;
    }

    @Override
    public String queryVideoTranslate(String taskId) {
        var res = api.videoTranslateQuery(new FengniaoReq.VideoTranslateQuery(taskId));
        return res != null ? res.toString() : "{}";
    }

    @Override
    public String scrapeProduct(String url) {
        log.info("蜂鸟 AI 商品采集: url={}", url);
        var res = api.productScrape(new FengniaoReq.ProductScrape(url));
        return res != null ? res.toString() : "{}";
    }

    @Override
    public long getBalance() {
        var res = api.balance();
        return res != null && res.getData() != null && res.getData().getBalance() != null ? res.getData().getBalance() : 0;
    }

    /**
     * 从蜂鸟响应中提取图片 URL（通用：artifacts 列表第一个 url）
     */
    private String extractImageUrl(FengniaoRes.ApiResponse<FengniaoRes.ImageResult> res, String action) {
        if (res == null || res.getData() == null || res.getData().getArtifacts() == null || res.getData().getArtifacts().isEmpty()) {
            log.warn("蜂鸟 AI {} 返回空: code={} message={}", action, res != null ? res.getCode() : "null", res != null ? res.getMessage() : "null");
            return null;
        }
        return res.getData().getArtifacts().get(0).getUrl();
    }
}
