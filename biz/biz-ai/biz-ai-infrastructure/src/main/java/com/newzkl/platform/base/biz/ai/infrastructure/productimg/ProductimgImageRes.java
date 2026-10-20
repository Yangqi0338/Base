package com.newzkl.platform.base.biz.ai.infrastructure.productimg;

import cn.hutool.core.annotation.Alias;
import lombok.Data;

import java.util.List;

/**
 * 电商策略图像生成响应模型（强类型）
 *
 * <p>四场景共用 genId 任务号与 genStatus 状态口径, 结果字段随场景不同落在 data 内;
 * 供应商可能追加字段, 解析侧忽略未知属性</p>
 */
public final class ProductimgImageRes {

    private ProductimgImageRes() {
    }

    /**
     * 任务提交响应
     */
    @Data
    public static class SubmitResponse {

        /**
         * 状态码, 正常 200
         */
        private Integer code;

        /**
         * 消息体
         */
        private String message;

        /**
         * 响应对象
         */
        private SubmitData data;
    }

    /**
     * 任务提交响应对象
     */
    @Data
    public static class SubmitData {

        /**
         * 任务 id
         */
        private Long genId;
    }

    /**
     * 任务查询响应
     */
    @Data
    public static class QueryResponse {

        /**
         * 状态码, 正常 200
         */
        private Integer code;

        /**
         * 消息体
         */
        private String message;

        /**
         * 任务当前执行状态
         * @ext success 成功; failed 失败; running 执行中
         */
        private String genStatus;

        /**
         * 任务 id
         */
        private Long genId;

        /**
         * 响应对象
         */
        private QueryData data;
    }

    /**
     * 任务查询响应对象
     *
     * <p>四场景结果字段互异: 图文广告图取 image_url; 营销套图取 imgs; 主图套图取 output_images;
     * 详情页套图取 long_image 与 image_list, 计费与转存只认 image_list 五屏, 拼合长图不计</p>
     */
    @Data
    public static class QueryData {

        /**
         * 图文广告图单张出图地址
         */
        @Alias("image_url")
        private String imageUrl;

        /**
         * 营销广告套图地址列表
         */
        private List<String> imgs;

        /**
         * 商品主图套图地址列表
         */
        @Alias("output_images")
        private List<String> outputImages;

        /**
         * 详情页套图拼合长图地址
         * @ext 仅详情页套图返回, 不计入产出张数
         */
        @Alias("long_image")
        private String longImage;

        /**
         * 详情页套图每屏图片地址列表
         */
        @Alias("image_list")
        private List<String> imageList;

        /**
         * 失败类型
         * @ext 供应商判失败时在 data 内给出, 如 openai_llm_query_error
         */
        private String type;

        /**
         * 失败详情
         * @ext 供应商判失败时在 data 内给出, 顶层 message 恒为 success 不可用于定位
         */
        private String message;
    }
}
