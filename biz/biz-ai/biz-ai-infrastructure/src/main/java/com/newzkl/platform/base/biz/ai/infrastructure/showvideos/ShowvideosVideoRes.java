package com.newzkl.platform.base.biz.ai.infrastructure.showvideos;

import cn.hutool.core.annotation.Alias;
import lombok.Data;

/**
 * 电商展示视频响应模型（强类型）
 *
 * <p>提交返回任务号 genId, 查询返回 genStatus 状态与视频地址 data.video_url;
 * 供应商可能追加字段, 解析侧忽略未知属性</p>
 */
public final class ShowvideosVideoRes {

    private ShowvideosVideoRes() {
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
     */
    @Data
    public static class QueryData {

        /**
         * 生成视频地址
         */
        @Alias("video_url")
        private String videoUrl;

        /**
         * 失败类型
         * @ext 供应商判失败时在 data 内给出, 顶层 message 恒为 success 不可用于定位
         */
        private String type;

        /**
         * 失败详情
         * @ext 供应商判失败时在 data 内给出
         */
        private String message;
    }
}
