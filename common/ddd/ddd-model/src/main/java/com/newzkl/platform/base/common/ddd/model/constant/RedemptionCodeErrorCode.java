package com.newzkl.platform.base.common.ddd.model.constant;

import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 兑换码错误码
 *
 * <p>号段 2700-2799</p>
 */
@Getter
@AllArgsConstructor
public enum RedemptionCodeErrorCode implements ErrorCode {

    CODE_NOT_FOUND(2700, "兑换码不存在"),
    CODE_USED(2701, "兑换码已被使用"),
    CODE_EXPIRED(2702, "兑换码已过期"),
    CODE_CANCELLED(2703, "兑换码已作废"),
    BATCH_NOT_FOUND(2704, "兑换码批次不存在"),
    BATCH_NOT_ACTIVE(2705, "兑换活动未开始或已结束"),
    BATCH_STATE_INVALID(2706, "兑换码批次当前状态不允许该操作"),
    RELATION_TYPE_UNSUPPORTED(2707, "关联类型暂不支持"),
    RELATION_PACKAGE_INVALID(2708, "关联套餐必须是服务套餐"),
    APPLICABLE_SCOPE_INVALID(2709, "适用对象必须是关联套餐可售范围的子集"),
    VALIDITY_TIME_INVALID(2710, "兑换开始时间必须早于兑换截止时间"),
    ACCOUNT_LIMIT_EXCEEDED(2711, "已达到单账号兑换限制"),
    IDENTITY_NOT_APPLICABLE(2712, "当前身份不适用该兑换码"),
    FREQUENT_OPERATION(2713, "请勿频繁操作,稍后再试"),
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
