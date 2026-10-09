package com.newzkl.platform.base.biz.ai.model.image;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 生图结果查询请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageTaskResultReq {

    /**
     * 本平台任务号
     */
    @NotBlank @Size(max = 64)
    private String taskNo;
}
