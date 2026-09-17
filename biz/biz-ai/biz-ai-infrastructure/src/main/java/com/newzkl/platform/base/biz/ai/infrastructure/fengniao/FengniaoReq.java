package com.newzkl.platform.base.biz.ai.infrastructure.fengniao;

/**
 * 蜂鸟 AI 请求模型（强类型，替代 Map<String, Object> 魔法值）
 *
 * @author KC
 */
public final class FengniaoReq {

    private FengniaoReq() {}

    /**
     * 文生图请求
     */
    public record ImageGenerate(String prompt, String aspectRatio, String modelAlias) {}

    /**
     * 参考图改图请求
     */
    public record ImageTransform(String imageUrl, String prompt, String aspectRatio) {}

    /**
     * 抠图请求
     */
    public record ImageCutout(String imageUrl) {}

    /**
     * 高清增强请求
     */
    public record ImageEnhance(String imageUrl, String resolution) {}

    /**
     * 视频翻译创建请求
     */
    public record VideoTranslateCreate(String videoUrl, String sourceLanguage, String targetLanguage) {}

    /**
     * 视频翻译查询请求
     */
    public record VideoTranslateQuery(String taskId) {}

    /**
     * 商品采集请求
     */
    public record ProductScrape(String url) {}
}
