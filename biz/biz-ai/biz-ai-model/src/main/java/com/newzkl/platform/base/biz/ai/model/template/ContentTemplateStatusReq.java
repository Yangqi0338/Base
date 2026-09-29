package com.newzkl.platform.base.biz.ai.model.template;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 提示词模板状态操作请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContentTemplateStatusReq {

    /**
     * 模板主键
     */
    @NotNull
    private Long id;
}