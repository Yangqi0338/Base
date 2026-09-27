package com.newzkl.platform.base.biz.ai.infrastructure.huiwa;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * 绘蛙生图响应模型（强类型，替代 Map 魔法值）
 *
 * <p>供应商可能追加字段, 故对未知属性不敏感</p>
 */
public final class HuiwaImageRes {

    private HuiwaImageRes() {
    }

    /**
     * 任务提交响应
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SubmitResponse {

        /**
         * 是否成功
         */
        private Boolean success;

        /**
         * 供应商任务号
         */
        private Long taskId;

        /**
         * 错误码
         */
        private String errorCode;

        /**
         * 错误信息
         */
        private String errorMsg;

        /**
         * 链路追踪 ID
         */
        private String traceId;
    }

    /**
     * 结果查询响应
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class QueryResponse {

        /**
         * 是否成功
         */
        private Boolean success;

        /**
         * 主任务 ID
         */
        private Long taskId;

        /**
         * 主任务状态值, 2 生成中 / 4 生成成功 / -1 生成失败 / -2 安全审核不通过
         */
        private Integer statusValue;

        /**
         * 主任务状态名
         */
        private String statusName;

        /**
         * 生成图片 URL 列表
         */
        private List<String> imageUrls;

        /**
         * 生成图片完整信息列表
         */
        private List<ImageResult> imageResults;

        /**
         * 错误码
         */
        private String errorCode;

        /**
         * 错误信息
         */
        private String errorMsg;

        /**
         * 链路追踪 ID
         */
        private String traceId;
    }

    /**
     * 单张生成图片信息
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ImageResult {

        /**
         * 子任务 ID
         */
        private Long taskId;

        /**
         * 子任务状态值
         */
        private Integer statusValue;

        /**
         * 子任务状态名
         */
        private String statusName;

        /**
         * 生成图片 URL
         */
        private String imageUrl;

        /**
         * 生成图片类型, 仅商品套图返回
         */
        private Integer imageType;

        /**
         * 图片宽度(像素)
         */
        private Integer width;

        /**
         * 图片高度(像素)
         */
        private Integer height;

        /**
         * 子任务耗时(秒)
         */
        private Long duration;
    }
}
