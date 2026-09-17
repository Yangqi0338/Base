package com.newzkl.platform.base.biz.user.model.token.req;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 购买 Token 请求
 *
 * @param accountId 账号 ID（必填）
 * @param amount    购买数量（必填，最小 1）
 * @author KC
 */
public record PurchaseTokenReq(
        @NotNull(message = "accountId 不能为空")
        Long accountId,

        @NotNull(message = "amount 不能为空")
        @Min(value = 1, message = "amount 最小为 1")
        Long amount
) {
}
