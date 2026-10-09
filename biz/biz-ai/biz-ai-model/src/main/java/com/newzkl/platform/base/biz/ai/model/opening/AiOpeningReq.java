package com.newzkl.platform.base.biz.ai.model.opening;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 开场白请求
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiOpeningReq {

    /**
     * Agent 类型前缀
     * @ext 取值 bi/selection/shopping/listing/assistant, 缺省 assistant
     */
    @NotBlank(message = "agentType 不能为空")
    private String agentType;
}
