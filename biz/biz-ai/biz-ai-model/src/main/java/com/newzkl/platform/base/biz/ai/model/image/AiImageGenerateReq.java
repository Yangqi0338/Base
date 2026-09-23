package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiImageScene;
import jakarta.validation.constraints.NotBlank;

/**
 * AI 生图请求
 *
 * @author Reach
 */
public record AiImageGenerateReq(
        /** 请求幂等键(前端生成, 重复提交同键被拒) */
        @NotBlank(message = "幂等键不能为空") String idempotentKey,
        /** 商品图地址(图生图保真基准) */
        @NotBlank(message = "商品图不能为空") String imageUrl,
        /** 场景卡片 */
        AiImageScene scene) {
}
