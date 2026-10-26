package com.newzkl.platform.base.common.ddd.model.constant;

import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 会员礼包订单错误码
 *
 * <p>号段 1500-1599</p>
 *
 * @author muc_fang
 * @Description:
 * @date 2023/7/2816:16
 */
@Getter
@AllArgsConstructor
public enum PackOrderErrorCode implements ErrorCode {

    ORDER_TIME_OUT(1500, "订单已过期"),
    GOODS_DOWN(1501, "商品已下架"),
    STATE(1502, "订单状态错误"),
    ALREADY_LEVEL(1504, "已是该等级"),
    LEVEL_UP_ERROR(1505, "礼包检查失败"),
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
