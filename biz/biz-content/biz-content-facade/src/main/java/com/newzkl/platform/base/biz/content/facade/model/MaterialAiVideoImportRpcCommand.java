package com.newzkl.platform.base.biz.content.facade.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * AI 视频转存商品短视频素材入参
 */
@Data
public class MaterialAiVideoImportRpcCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 当前账号 ID
     */
    @NotNull
    private Long accountId;

    /**
     * 关联商品 ID
     */
    @NotNull
    private Long spuId;

    /**
     * AI 生成任务号
     */
    @NotBlank
    @Size(max = 64)
    private String taskNo;

    /**
     * 原片视频地址
     */
    @NotBlank
    @Size(max = 512)
    private String url;

    /**
     * 视频时长(毫秒)
     */
    @NotNull
    private Integer durationMs;
}
