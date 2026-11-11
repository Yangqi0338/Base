package com.newzkl.platform.base.common.ddd.model.constant;

import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 财务域错误码
 *
 * <p>号段 2400-2499 与 4000-4099, 后者为充值提现限额历史子段</p>
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum FinanceErrorCode implements ErrorCode {

    /** 订单状态异常 */
    STATE_ERROR(2400, "订单状态异常"),
    /** 未创建三方账户 */
    NOT_OPEN_ACCOUNT(2401, "未创建三方账户"),
    /** 算力兑换比例未配置 */
    COMPUTING_RATIO_NOT_CONFIGURED(2402, "算力兑换比例未配置"),
    /** 算力账户不可提现 */
    COMPUTING_WITHDRAW_NOT_ALLOWED(2403, "算力账户不可提现"),
    /** 算力余额不足 */
    COMPUTING_BALANCE_NOT_ENOUGH(2404, "算力余额不足，请先充值"),
    /** 小于最小提现金额 */
    LESS_THAN_MINIMUM_WITHDRAWAL_AMOUNT(4001, "小于最小提现金额"),
    /** 大于单日提现最高金额 */
    GREATER_THAN_MAXIMUM_DAILY_WITHDRAWAL_AMOUNT(4002, "大于单日提现最高金额"),
    /** 小于最小充值金额 */
    LESS_THAN_MINIMUM_RECHARGE_AMOUNT(4003, "小于最小充值金额"),
    /** 单笔充值金额超出上下限 (占位符依次为最低、最高金额, 单位元) */
    RECHARGE_AMOUNT_OUT_OF_RANGE(4004, "单笔充值金额须在{}元至{}元之间"),
    ;

    /**
     * 状态码
     */
    private final Integer code;
    /**
     * 状态码对应说明文案
     */
    private final String message;
}
