package com.newzkl.platform.base.common.ddd.model.constant;

import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 账号权益错误码
 *
 * <p>号段 2600-2699</p>
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum EntitlementErrorCode implements ErrorCode {

    ENTITLEMENT_INVALID(2600, "权益参数不完整"),
    ENTITLEMENT_VALIDITY_INVALID(2601, "套餐有效期必须大于0"),
    ENTITLEMENT_LEVEL_NOT_FOUND(2602, "权益等级不存在"),
    ENTITLEMENT_LEVEL_DISABLED(2603, "权益等级未启用"),
    ENTITLEMENT_LEVEL_MISMATCH(2604, "权益等级与端或权益场景不匹配"),
    ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED(2605, "当前仅支持同等级套餐续费，暂不支持升级或降级，请到期后再变更等级"),
    ENTITLEMENT_NOT_FOUND(2606, "权益不存在"),
    ENTITLEMENT_REQUIRED(2607, "请先开通{}套餐"),
    ENTITLEMENT_LEVEL_INSUFFICIENT(2608, "当前套餐等级不足"),
    ;

    /**
     * 错误码
     */
    private final Integer code;

    /**
     * 错误文案
     */
    private final String message;
}
