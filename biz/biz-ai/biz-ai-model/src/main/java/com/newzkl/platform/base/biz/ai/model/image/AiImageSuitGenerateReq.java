package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 生成商品详情页（商详套图）请求
 *
 * <p>基于商品图与商品信息批量产出商详套图, 商品类目决定场景匹配, 质量档位决定生成效果;
 * 按张计费, 出图张数为本场景的商详套图张数</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageSuitGenerateReq {

    /**
     * 使用的模型 ID
     */
    @NotNull
    private Long modelId;

    /**
     * 商品图 URL 列表
     * @ext 同一商品, 1-5 张
     */
    @NotNull
    @Size(min = 1, max = 5)
    private List<@NotBlank @Size(max = 1024) String> imageUrls;

    /**
     * 商品信息
     * @ext 供应商据此提炼卖点与画面, 上限 2500 字符
     */
    @NotBlank
    @Size(max = 2500)
    private String productFeatures;

    /**
     * 商品类目
     * @ext 供应商按类目匹配生成策略
     */
    @NotNull
    private AiEnum.ImageClassify imageContentType;

    /**
     * 出图张数
     * @ext 商详套图张数, 1-8, 按张计费
     */
    @NotNull
    @Min(1)
    @Max(8)
    private Integer count;

    /**
     * 生图质量档位
     * @ext 空取默认效果更优
     */
    private AiEnum.ImageTaskQuality taskQuality;

    /**
     * 生成图比例
     * @ext 可选, 空取供应商默认 3:4
     */
    @Pattern(regexp = "1:1|3:4|4:3|9:16|16:9")
    private String ratio;

    /**
     * 幂等键
     * @ext 前端一次点击一个键, 防重复建任务重复扣减
     */
    @NotBlank
    @Size(max = 64)
    private String idempotentKey;
}