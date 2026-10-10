package com.newzkl.platform.base.biz.ai.infrastructure.fengniao;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImageGenerate {

        /**
         * 生图提示词
         */
        private String prompt;

        /**
         * 出图比例
         */
        private String aspectRatio;

        /**
         * 模型别名
         */
        private String modelAlias;
    }

    /**
     * 参考图改图请求
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImageTransform {

        /**
         * 参考图地址
         */
        private String imageUrl;

        /**
         * 改图提示词
         */
        private String prompt;

        /**
         * 出图比例
         */
        private String aspectRatio;
    }

    /**
     * 抠图请求
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImageCutout {

        /**
         * 待抠图地址
         */
        private String imageUrl;
    }

    /**
     * 高清增强请求
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImageEnhance {

        /**
         * 待增强图地址
         */
        private String imageUrl;

        /**
         * 目标分辨率
         */
        private String resolution;
    }

    /**
     * 视频翻译创建请求
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VideoTranslateCreate {

        /**
         * 视频地址
         */
        private String videoUrl;

        /**
         * 源语言
         */
        private String sourceLanguage;

        /**
         * 目标语言
         */
        private String targetLanguage;
    }

    /**
     * 视频翻译查询请求
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VideoTranslateQuery {

        /**
         * 翻译任务 ID
         */
        private String taskId;
    }

    /**
     * 商品采集请求
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductScrape {

        /**
         * 商品链接
         */
        private String url;
    }
}
