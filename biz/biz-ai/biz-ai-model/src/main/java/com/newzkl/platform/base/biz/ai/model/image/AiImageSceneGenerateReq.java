package com.newzkl.platform.base.biz.ai.model.image;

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
 * 生成场景图请求
 *
 * <p>按张计费: 场景图一档单张售价</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageSceneGenerateReq {

    /**
     * 使用的模型 ID
     */
    @NotNull
    private Long modelId;

    /**
     * 商品图 URL 列表
     * @ext 同一商品, 1-4 张, 图生图保真底图
     */
    @NotNull @Size(min = 1, max = 4)
    private List<@NotBlank @Size(max = 1024) String> imageUrls;

    /**
     * 商品描述
     * @ext 提示词, 空则取运营配置的提示词模板; 供应商侧上限 1000 字符
     */
    @Size(max = 1000)
    private String itemDescription;

    /**
     * 出图张数
     * @ext 空取默认值 1, 单次上限 4
     */
    @Min(1) @Max(4)
    private Integer count;

    /**
     * 生成图比例
     * @ext 空取默认值 1:1
     */
    @Pattern(regexp = "1:1|3:4|4:3|9:16|16:9")
    private String ratio;

    /**
     * 生成图分辨率
     * @ext 空取默认值 4K
     */
    @Pattern(regexp = "1K|2K|4K")
    private String resolution;

    /**
     * 幂等键
     * @ext 前端一次点击一个键, 防重复建任务重复扣减
     */
    @NotBlank @Size(max = 64)
    private String idempotentKey;
}
