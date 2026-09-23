package com.newzkl.platform.base.biz.ai.model.compute;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 算力赠送请求(运营向)
 *
 * @author Reach
 */
public record AiComputeGiftReq(
        /** 供应商账号ID */
        @NotNull(message = "供应商不能为空") Long supplierId,
        /** 赠送算力值 */
        @NotNull(message = "赠送算力不能为空") @Min(value = 1, message = "赠送算力必须大于0") Integer compute,
        /** 赠送事由(落动账备注) */
        @NotBlank(message = "赠送事由不能为空") String reason) {
}
