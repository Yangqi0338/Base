package com.newzkl.platform.base.biz.ai.model.video;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 视频生成请求
 *
 * <p>图生广告片单入口, 分辨率决定走 720P 或 1080P 生成接口</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiVideoGenerateReq {

    /**
     * 模型标识
     */
    @NotNull
    private Long modelId;

    /**
     * 请求幂等标识
     */
    @NotBlank
    @Size(max = 64)
    private String idempotentKey;

    /**
     * 首帧广告图地址
     * @ext 单张, 尺寸不超过 2048*2048
     */
    @NotBlank
    private String imageUrl;

    /**
     * 干预提示词
     * @ext 选填, 为空由供应商发挥
     */
    @Size(max = 3000)
    private String prompt;

    /**
     * 解说语言
     * @ext 选填, 空取默认中文, 支持中文/英文/韩文/日文/泰文
     */
    private String language;

    /**
     * 面向地域
     * @ext 选填, 空取默认中国, 支持中国/欧美/韩国/日本/泰国
     */
    private String area;

    /**
     * 视频比例
     * @ext 16:9/4:3/1:1/3:4/9:16
     */
    @NotBlank
    private String ratio;

    /**
     * 视频分辨率
     * @ext 720 或 1080, 决定调用的生成接口
     */
    @NotBlank
    private String resolution;
}
