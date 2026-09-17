package com.newzkl.platform.base.biz.user.model.token;

import java.time.LocalDateTime;

/**
 * AI Token 消耗日志 VO
 *
 * @author KC
 */
public record AiTokenLogVO(
        Long id,
        Long accountId,
        Long amount,
        String action,
        String remark,
        LocalDateTime createTime
) {
}
