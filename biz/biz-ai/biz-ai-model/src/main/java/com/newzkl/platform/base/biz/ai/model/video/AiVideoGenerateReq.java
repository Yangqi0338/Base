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

    /**
     * 关联商品主键
     * @ext 选填; 携带时任务成功后自动转存首条原片为商品短视频并关联该商品
     */
    private Long spuId;
}
