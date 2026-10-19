package com.newzkl.platform.base.biz.ai.model.image;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品主图套图生成请求
 *
 * <p>输入 1~5 张同 SKU 商品图, 统一规划视觉风格、单图主题与文案分工, 一次产出 5 张风格统一、
 * 内容互补的非白底图文广告主图; 固定出 5 张, 无出图数量参数</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageMainImageGenerateReq {

    /**
     * 使用的模型 ID
     */
    @NotNull
    private Long modelId;

    /**
     * 同 SKU 商品图地址列表
     * @ext 1~5 张, 按上传顺序逐张转存
     */
    @NotNull
    @Size(min = 1, max = 5)
    private List<String> images;

    /**
     * 出图画幅
     * @ext 仅支持 1:1(1440x1440) 或 3:4(1440x1920); 空时取场景配置 ratios 首项
     */
    @Pattern(regexp = "1:1|3:4")
    private String formatMode;

    /**
     * 补充生成要求
     * @ext 可填写商品名、类目、品牌名、商品描述、品牌色及其他补充要求
     */
    @Size(max = 1000)
    private String userInput;

    /**
     * 幂等键
     */
    @NotBlank
    @Size(max = 64)
    private String idempotentKey;
}
