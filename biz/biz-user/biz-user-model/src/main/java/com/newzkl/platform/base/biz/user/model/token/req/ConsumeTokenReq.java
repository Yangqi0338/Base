package com.newzkl.platform.base.biz.user.model.token.req;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 消耗 Token 请求
 *
 * @param accountId 账号 ID（必填，由 Controller 从 SecurityUtils 注入）
 * @param amount    消耗数量（必填，最小 1）
 * @param action    动作（必填，CHAT / IMAGE / VIDEO 等）
 * @param remark    备注（可选）
 * @author KC
 */
public record ConsumeTokenReq(
        @NotNull(message = "accountId 不能为空")
        Long accountId,

        @NotNull(message = "amount 不能为空")
        @Min(value = 1, message = "amount 最小为 1")
        Long amount,

        @NotBlank(message = "action 不能为空")
        String action,

        String remark
) {
}
