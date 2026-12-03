package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品详情页套图生成请求
 *
 * <p>输入产品白底图与内容要求, 设计商详长图说服策略, 产出由 5 屏图片组成的产品商详长图;
 * 固定出 5 屏, 无出图数量与画幅参数, 拼合长图不单独计费</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageDetailPageGenerateReq {

    /**
     * 使用的模型 ID
     */
    @NotNull
    private Long modelId;

    /**
     * 产品白底图地址
     */
    @NotBlank
    @Size(max = 1024)
    private String imageUrl;

    /**
     * 内容要求描述
     * @ext 可填写商品信息、画面元素、说服策略等内容
     */
    @Size(max = 2500)
    private String prompt;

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
