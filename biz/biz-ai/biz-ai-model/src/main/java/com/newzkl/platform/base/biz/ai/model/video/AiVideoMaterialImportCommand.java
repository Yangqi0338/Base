package com.newzkl.platform.base.biz.ai.model.video;

import lombok.Data;

/**
 * AI 视频转存素材库入参
 */
@Data
public class AiVideoMaterialImportCommand {

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 关联商品 ID
     */
    private Long spuId;

    /**
     * 平台任务号
     */
    private String taskNo;

    /**
     * 原片视频地址
     */
    private String url;

    /**
     * 视频时长(毫秒)
     */
    private Integer durationMs;
}
