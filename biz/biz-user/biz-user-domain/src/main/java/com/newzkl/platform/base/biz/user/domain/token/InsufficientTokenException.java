package com.newzkl.platform.base.biz.user.domain.token;

import com.newzkl.platform.base.common.core.model.constant.AiTokenErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;

/**
 * Token 余额不足异常（参考 AccountErrorCode 模式）
 *
 * @author KC
 */
public class InsufficientTokenException extends BusinessException {
    public InsufficientTokenException(Long accountId, Long required, Long remaining) {
        super(AiTokenErrorCode.INSUFFICIENT_TOKEN, "账号 %d Token 余额不足，需要 %d，剩余 %d".formatted(accountId, required, remaining));
    }
}
