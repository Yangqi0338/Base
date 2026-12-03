package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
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
     * 出图比例
     * @ext 取场景配置 ratios 之一, 空时取配置首项; 后端按比例换算供应商所需宽高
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

    /**
     * 模板类目（使用场景）
     * @ext 前端选择模板类目后传入，AI创建时保存在任务中，前端经 /material/upload 转素材时携带
     */
    private AiEnum.PromptCategory category;
}
