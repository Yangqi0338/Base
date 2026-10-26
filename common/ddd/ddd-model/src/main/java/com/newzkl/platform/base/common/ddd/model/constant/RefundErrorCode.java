package com.newzkl.platform.base.common.ddd.model.constant;


import com.newzkl.platform.base.common.core.model.exception.ErrorCode;

/**
 * 售后错误码
 *
 * <p>号段 2200-2299</p>
 *
 * @author muc_fang
 * @Description:
 * @date 2023/8/1714:52
 */
public enum RefundErrorCode implements ErrorCode {

    ORDER_STATE_CANNOT(2201, "订单非可售后状态, 无法售后"),
    OUT_ADDRESS_NOT_REFUND(2202, "请先申请售后，再获取退货地址"),
    OUTER_ORDER_SENDING_CANNOT(2203, "外部订单派单后不允许处理售后"),
    /**
     * 一般异常 2208
     */
    SKU_REFUNDING_COUNT(2208, "修改商品售后中数量失败"),
    /**
     * 售后状态
     */
    STATE_CONFLICT(2204, "售后状态已变更，请刷新后重试"),
    STATE_TRANSIT_INVALID(2205, "售后状态流转非法: {}"),
    STATE_DERIVE_FAILED(2206, "售后状态推导失败: {}"),
    NOT_EXISTS(2207, "售后单不存在"),
    ;
    /**
     * 构造函数
     * @param code
     * @param message
     */
    RefundErrorCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 状态码
     */
    private final Integer code;

    /**
     * 状态码对应说明文案
     */
    private final String message;

    @Override
    public Integer getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
