package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;

/**
 * 视频产物转存进度
 */
@Data
public class AiVideoResultDTO {
    /**
     * 供应商视频地址
     */
    private String providerVideoUrl;
    /**
     * 供应商封面地址
     */
    private String providerCoverUrl;
    /**
     * 实际视频秒数
     */
    private Long duration;
    /**
     * 我方视频地址
     */
    private String videoUrl;
    /**
     * 我方封面地址
     */
    private String coverUrl;
    /**
     * 我方视频对象键
     */
    private String videoKey;
    /**
     * 我方封面对象键
     */
    private String coverKey;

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
     * 封面文件大小
     * @ext 单位字节
     */
    private Long coverSizeBytes;

    /**
     * 封面存储校验值
     */
    private String coverHash;
}
