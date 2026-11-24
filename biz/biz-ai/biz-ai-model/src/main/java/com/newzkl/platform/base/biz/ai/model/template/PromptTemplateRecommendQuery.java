package com.newzkl.platform.base.biz.ai.model.template;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 提示词模板推荐查询
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PromptTemplateRecommendQuery {

    /**
     * AI 使用场景编码
     */
    @NotNull
    private AiEnum.ModelSceneCode sceneCode;

    /**
     * 提示词分类
     * @ext 选填, 为空时返回全部分类
     */
    private AiEnum.PromptCategory category;
}