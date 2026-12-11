package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
     * 出图比例
     * @ext 取场景配置 ratios 之一(1:1=1440x1440, 3:4=1440x1920), 空时取配置首项
     */
    @Size(max = 16)
    private String ratio;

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
