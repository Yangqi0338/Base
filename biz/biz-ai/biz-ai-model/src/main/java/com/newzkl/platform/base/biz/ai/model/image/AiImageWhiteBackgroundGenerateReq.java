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
 * 生成白底图（商品换背景）请求
 *
 * <p>按张计费: 白底图一档单张售价; 供应商按商品类目匹配背景风格, 输出尺寸跟随商品原图</p>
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
     * 商品图 URL
     * @ext 仅支持 1 张, 图生图保真底图
     */
    @NotBlank
    @Size(max = 1024)
    private String imageUrl;

    /**
     * 商品类目
     * @ext 取 AiImageClassify 编码
     */
    @NotNull
    private AiImageClassify classifyId;

    /**
     * 出图张数
     * @ext 空取默认值 1, 单次上限 8
     */
    @Min(1)
    @Max(8)
    private Integer count;

    /**
     * 文生背景提示词
     * @ext 换背景采用的背景描述, 上限 500 字符
     */
    @NotBlank
    @Size(max = 500)
    private String prompt;

    /**
     * 幂等键
     * @ext 前端一次点击一个键, 防重复建任务重复扣减
     */
    @NotBlank
    @Size(max = 64)
    private String idempotentKey;
}