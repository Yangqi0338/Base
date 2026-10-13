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
 * <p>基于商品图与商品信息产出商品首图与商详套图两类素材, 商品类目决定场景匹配, 质量档位决定生成效果;
 * 按出图类型分别选张数, 至少选一类, 按两类张数合计计费</p>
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
     * 商品首图张数
     * @ext 可选; 对应出图类型 imageType=1, 1-8, 与商详套图张数至少填一项
     */
    @Min(1)
    @Max(8)
    private Integer coverCount;

    /**
     * 商详套图张数
     * @ext 可选; 对应出图类型 imageType=5, 1-8, 与商品首图张数至少填一项
     */
    @Min(1)
    @Max(8)
    private Integer detailCount;

    /**
     * 生图质量档位
     * @ext 空取默认效果更优
     */
    private AiEnum.ImageTaskQuality taskQuality;

    /**
     * 生成图比例
     * @ext 可选, 空取模型场景配置支持比例首项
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