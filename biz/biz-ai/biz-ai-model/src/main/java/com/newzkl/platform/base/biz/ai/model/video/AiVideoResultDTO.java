package com.newzkl.platform.base.biz.ai.model.video;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * 视频产物转存进度
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiVideoResultDTO {

    /**
     * 供应商视频地址
     */
    private String providerVideoUrl;

    /**
     * 我方视频地址
     */
    private String videoUrl;

    /**
     * 我方视频对象键
     */
    private String videoKey;

    /**
     * 视频文件大小
     * @ext 单位字节
     */
    private Long videoSizeBytes;

    /**
     * 视频存储校验值
     */
    private String videoHash;

    /**
     * 七牛水印处理任务号
     */
    private String watermarkPersistentId;

    /**
     * 水印提交尝试次数
     */
    private Integer watermarkAttempts;

    /**
     * 水印最近一次提交时间
     * @ext 毫秒时间戳
     */
    private Long watermarkSubmittedAt;

    /**
     * 带水印视频地址
     */
    private String watermarkedVideoUrl;

    /**
     * 带水印视频对象键
     */
    private String watermarkedVideoKey;
}
