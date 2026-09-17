package com.newzkl.platform.base.biz.ai.infrastructure.fengniao;

import java.util.List;

/**
 * 蜂鸟 AI 响应模型（强类型，替代 Map<String, Object> 魔法值）
 *
 * @author KC
 */
public final class FengniaoRes {

    private FengniaoRes() {}

    /**
     * 通用响应壳
     */
    public record ApiResponse<T>(String code, String message, T data) {}

    /**
     * 图片生成/改图/抠图/增强 响应
     */
    public record ImageResult(List<Artifact> artifacts) {
        public record Artifact(String url, String role) {}
    }

    /**
     * 视频翻译创建响应
     */
    public record VideoTranslateCreateResult(String taskId) {}

    /**
     * 视频翻译查询响应
     */
    public record VideoTranslateQueryResult(String status, String videoUrl, String taskId) {}

    /**
     * 商品采集响应
     */
    public record ProductScrapeResult(String title, String description, String price, String imageUrl) {}

    /**
     * 余额查询响应
     */
    public record BalanceResult(Long balance) {}
}
