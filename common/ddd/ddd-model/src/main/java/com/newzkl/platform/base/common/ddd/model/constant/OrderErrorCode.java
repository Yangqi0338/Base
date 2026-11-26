package com.newzkl.platform.base.common.ddd.model.constant;


import com.newzkl.platform.base.common.core.model.exception.ErrorCode;

/**
 * 订单错误码
 *
 * <p>号段 2000-2099</p>
 *
 * @author muc_fang
 * @Description: 订单异常信息
 * @date 2023/8/1714:52
 */
public enum OrderErrorCode implements ErrorCode {

    /**
     * 下单
     */
    NOT_SELECT(2001, "存在非选品商品:{}"),
    PARAM_CREATE_GOODS_DELIVER(2002, "存在超出配送区域的商品:{}"),
    AMOUNT_LESS(2003, "余额不足"),
    NOT_EXISTS(2004, "未找到订单"),
    /**
     * 流转
     */
    STATE_ERROR(2010, "订单状态异常"),
    REFUND_FAIL(2011, "售后失败:{}"),
    /**
     * 会员删单
     */
    MEMBER_DELETE_STATE_ERROR(2012, "仅已完成的订单可以删除"),
    /**
     * 修改收货地址
     */
    SHIP_CHANGE_STATE_ERROR(2013, "当前订单状态【{}】不允许变更收货地址"),
    SHIP_CHANGE_GOODS_EMPTY(2014, "未查询到订单商品"),
    SHIP_CHANGE_GOODS_NOT_FOUND(2015, "未查询到商品"),
    SHIP_CHANGE_EXTERNAL_GOODS(2016, "外部商品不支持修改收货地址"),
    FREIGHT_CHANGED(2017, "运费发生变动，无法修改，请重新下单"),
    SHIP_CHANGE_FAILED(2018, "修改收货地址失败，请稍后重试"),
    /**
     * 缓存与并发
     */
    PREPAY_ORDER_CACHE_INVALID(2019, "预支付订单缓存数据异常，请重新下单"),
    STATE_CONFLICT(2020, "订单状态已变更，请刷新后重试"),
    /**
     * 状态机
     */
    STATE_TRANSIT_INVALID(2021, "订单状态流转非法: {}"),
    SKU_STATE_TRANSIT_INVALID(2022, "SKU订单状态流转非法: {}"),
    STATE_DERIVE_FAILED(2023, "订单状态推导失败: {}"),
    SKU_STATE_DERIVE_FAILED(2024, "SKU订单状态推导失败: {}"),
    RECEIVE_REFUNDING(2025, "订单存在售后中的商品，暂不能确认收货"),
    GOODS_NOT_LISTED(2026, "商品未上架,spuId为：{}"),
    /**
     * 组合支付
     */
    PAY_WAY_REQUIRED(2027, "请至少选择一种支付方式"),
    ;

    /**
     * 构造函数
     * @param code
     * @param message
     */
    OrderErrorCode(Integer code, String message) {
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
