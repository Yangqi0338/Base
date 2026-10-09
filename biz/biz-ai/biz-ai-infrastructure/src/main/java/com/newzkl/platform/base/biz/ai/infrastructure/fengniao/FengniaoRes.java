package com.newzkl.platform.base.biz.ai.infrastructure.fengniao;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApiResponse<T> {

        /**
         * 响应码
         */
        private String code;

        /**
         * 响应消息
         */
        private String message;

        /**
         * 响应数据
         */
        private T data;
    }

    /**
     * 图片生成/改图/抠图/增强 响应
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImageResult {

        /**
         * 出图产物列表
         */
        private List<Artifact> artifacts;

        /**
         * 出图产物
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Artifact {

            /**
             * 产物地址
             */
            private String url;

            /**
             * 产物角色
             */
            private String role;
        }
    }

    /**
     * 视频翻译创建响应
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VideoTranslateCreateResult {

        /**
         * 翻译任务 ID
         */
        private String taskId;
    }

    /**
     * 视频翻译查询响应
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VideoTranslateQueryResult {

        /**
         * 任务状态
         */
        private String status;

        /**
         * 翻译结果视频地址
         */
        private String videoUrl;

        /**
         * 翻译任务 ID
         */
        private String taskId;
    }

    /**
     * 商品采集响应
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductScrapeResult {

        /**
         * 商品标题
         */
        private String title;

        /**
         * 商品描述
         */
        private String description;

        /**
         * 商品价格
         */
        private String price;

        /**
         * 商品主图地址
         */
        private String imageUrl;
    }

    /**
     * 余额查询响应
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BalanceResult {

        /**
         * 剩余点数
         */
        private Long balance;
    }
}
