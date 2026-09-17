package com.newzkl.platform.base.biz.user.model.token;

import java.time.LocalDateTime;

/**
 * AI Token 账户 VO
 *
 * @param id              主键
 * @param accountId       账号 ID
 * @param identity        身份
 * @param remainingToken  剩余 Token
 * @param totalPurchased  累计购买
 * @param totalConsumed   累计消耗
 * @param lastConsumeTime 最后消耗时间
 * @author KC
 */
public record AiTokenAccountVO(
        Long id,
        Long accountId,
        String identity,
        Long remainingToken,
        Long totalPurchased,
        Long totalConsumed,
        LocalDateTime lastConsumeTime
) {
}
