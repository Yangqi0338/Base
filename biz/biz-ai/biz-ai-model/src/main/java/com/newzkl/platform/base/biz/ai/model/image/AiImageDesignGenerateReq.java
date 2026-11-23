package com.newzkl.platform.base.biz.ai.model.image;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 图片设计生图请求
 *
 * <p>文字描述必填, 参考图与比例可选; 数量、长度与比例最终以图片设计场景配置为准</p>
 */
@Data
public class AiImageDesignGenerateReq {

    /**
     * 使用的模型 ID
     */
    @NotNull
    private Long modelId;

    /**
     * 参考图地址列表
     * @ext 可选; 本期为单参考图, 数量以场景配置为准
     */
    private List<String> imageUrls;

    /**
     * 图片描述
     */
    @NotBlank
    private String userPrompt;

    /**
     * 出图比例
     * @ext 取场景配置 ratios 之一, 空时取配置首项
     */
    @Size(max = 16)
    private String ratio;

    /**
     * 幂等键
     */
    @NotBlank
    @Size(max = 64)
    private String idempotentKey;

    /**
     * 关联商品主键
     * @ext 选填; 仅随任务请求快照落库, 不参与生成逻辑
     */
    private Long spuId;
}
