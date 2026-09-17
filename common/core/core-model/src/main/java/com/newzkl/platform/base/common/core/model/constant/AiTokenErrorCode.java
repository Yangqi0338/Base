package com.newzkl.platform.base.common.core.model.constant;

import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI Token 错误码（参考 AccountErrorCode）
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum AiTokenErrorCode implements ErrorCode {

    INSUFFICIENT_TOKEN(801, "Token 余额不足"),
    TOKEN_ACCOUNT_NOT_FOUND(802, "Token 账户不存在"),
    TOKEN_PURCHASE_FAILED(803, "Token 购买失败"),
    TOKEN_CONSUME_FAILED(804, "Token 消耗失败"),
    ;

    private final Integer code;
    private final String message;
}
