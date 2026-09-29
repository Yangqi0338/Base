package com.newzkl.platform.base.biz.ai.model.template;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 提示词模板推荐查询
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContentTemplateRecommendQuery {

    /**
     * 模板类型
     */
    @NotBlank
    private String type;

    /**
     * AI 使用场景编码
     */
    @NotBlank
    private String sceneCode;
}