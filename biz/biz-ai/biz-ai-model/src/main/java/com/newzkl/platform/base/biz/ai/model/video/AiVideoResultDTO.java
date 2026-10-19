package com.newzkl.platform.base.biz.ai.model.video;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 视频产物转存进度
 */
@Data
@NoArgsConstructor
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
}
