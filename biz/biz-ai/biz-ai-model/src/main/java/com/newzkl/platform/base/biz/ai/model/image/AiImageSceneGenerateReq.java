package com.newzkl.platform.base.biz.ai.model.image;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 场景图生成请求（营销广告套图）
 *
 * <p>输入单张商品图与用户意图, 结合商品卖点、人群偏好或热点趋势, 产出 1~5 张营销广告套图;
 * 是否启用人群策略由 people 开关控制, 空时取场景配置默认</p>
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
     * 商品图地址列表
     * @ext 新 API 仅接收单张商品图, 列表长度恒为 1
     */
    @NotNull
    @Size(min = 1, max = 1)
    private List<String> imageUrls;

    /**
     * 用户意图
     * @ext 用户希望展示的商品卖点及文案信息, 支持风格、色调及生成场景
     */
    @Size(max = 1000)
    private String userPrompt;

    /**
     * 出图宽度
     * @ext 单位像素, 单边 768~2048, 宽高乘积须在 [589824, 4194304] 内, 由生成侧校验
     */
    @NotNull
    @Min(768)
    @Max(2048)
    private Integer width;

    /**
     * 出图高度
     * @ext 单位像素, 单边 768~2048, 宽高乘积须在 [589824, 4194304] 内, 由生成侧校验
     */
    @NotNull
    @Min(768)
    @Max(2048)
    private Integer height;

    /**
     * 套图张数
     * @ext 计费张数按该值计
     */
    @NotNull
    @Min(1)
    @Max(5)
    private Integer len;

    /**
     * 人群策略开关
     * @ext 是否使用人群策略指导生成; 空时取场景配置 ext.peopleEnabled
     */
    private Boolean people;

    /**
     * 幂等键
     */
    @NotBlank
    @Size(max = 64)
    private String idempotentKey;
}
