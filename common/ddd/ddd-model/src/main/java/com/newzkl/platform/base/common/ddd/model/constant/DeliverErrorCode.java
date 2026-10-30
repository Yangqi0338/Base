package com.newzkl.platform.base.common.ddd.model.constant;


import com.newzkl.platform.base.common.core.model.exception.ErrorCode;

/**
 * 履约发货错误码
 *
 * <p>号段 2300-2399</p>
 *
 * @author muc_fang
 * @Description:
 * @date 2023/8/1714:52
 */
public enum DeliverErrorCode implements ErrorCode {

    ORDER_STATE_CANNOT(2300, "非待发货状态, 无法发货, 订单ID : {}"),
    SKU_NOT(2301, "该商品未购买过"),
    /**
     * 一般异常 2302-2399
     */
    DELIVER_OVER(2302, "发货数量超出! SKU_ID : {}"),
    UPDATE_DELIVER_NUM(2303, "更新发货数量失败! SKU_ID : {}"),
    ORDER_REFUNDING(2304, "订单存在售后中的商品，暂不能发货"),
    DELIVER_EDIT_STATE_CANNOT(2305, "当前订单状态【{}】不允许修改物流信息");

    /**
     * 构造函数
     * @param code
     * @param message
     */
    DeliverErrorCode(Integer code, String message) {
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
