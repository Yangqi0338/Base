package com.newzkl.platform.base.biz.ai.model.bi;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * BI 查询请求（用户自然语言输入）
 *
 * @param message   用户自然语言问题（必填）
 * @param identity  当前身份（必填，由 Controller 从 SecurityUtils 注入）
 * @param accountId 当前账号 ID（必填，由 Controller 从 SecurityUtils 注入）
 * @param client    当前端（必填，由 Controller 从 SecurityUtils 注入）
 * @author KC
 */
public record BiChatReq(
        @NotBlank(message = "message 不能为空")
        String message,

        @NotNull(message = "identity 不能为空")
        AccountEnum.Identity identity,

        @NotNull(message = "accountId 不能为空")
        Long accountId,

        @NotNull(message = "client 不能为空")
        AccountEnum.Client client
) {
}
