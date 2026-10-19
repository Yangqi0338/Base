package com.newzkl.platform.base.biz.ai.model.image;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 白底图生成请求（图文广告图）
 *
 * <p>输入商品图与广告文案/风格/色调/场景描述, 自动识别商品主体与核心卖点, 生成单张图文海报;
 * 单次恒出 1 张, 无出图数量参数</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageWhiteBackgroundGenerateReq {

    /**
     * 使用的模型 ID
     */
    @NotNull
    private Long modelId;

    /**
     * 商品图地址
     */
    @NotBlank
    @Size(max = 1024)
    private String imageUrl;

    /**
     * 广告文案
     * @ext 画面中想体现的文案、风格、色调及场景
     */
    @NotBlank
    @Size(max = 500)
    private String prompt;

    /**
     * 出图宽度
     * @ext 单位像素, 取值 240~2048
     */
    @NotNull
    @Min(240)
    @Max(2048)
    private Integer width;

    /**
     * 出图高度
     * @ext 单位像素, 取值 240~2048
     */
    @NotNull
    @Min(240)
    @Max(2048)
    private Integer height;

    /**
     * 幂等键
     */
    @NotBlank
    @Size(max = 64)
    private String idempotentKey;
}
