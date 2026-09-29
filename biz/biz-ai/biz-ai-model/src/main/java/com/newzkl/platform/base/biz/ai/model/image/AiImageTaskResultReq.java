package com.newzkl.platform.base.biz.ai.model.image;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * AI 生图结果查询请求
 */
public record AiImageTaskResultReq(
        /**
         * 本平台任务号
         */
        @NotBlank @Size(max = 64) String taskNo) {
}
