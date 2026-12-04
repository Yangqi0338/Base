package com.newzkl.platform.base.common.core.wechat;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;

/**
 * 微信小程序枚举集合
 *
 * @author KC
 */
public class WxEnum implements Serializable {

    // ─── OAuth grant_type ─────────────────────────────────────────────────────

    /**
     * 微信 OAuth grant_type
     */
    @Getter
    @AllArgsConstructor
    public enum GrantType {

        /**
         * stable_token: 客户端凭证授权
         */
        CLIENT_CREDENTIAL("client_credential"),

        /**
         * jscode2session: 授权码换会话
         */
        AUTHORIZATION_CODE("authorization_code"),
        ;

        private final String code;
    }

    // ─── 发货订单状态（微信协议值，upload_shipping_info / get_order_list 通用）────

    /**
     * 微信发货订单状态（get_order_list order_state 字段）
     */
    @Getter
    @AllArgsConstructor
    public enum OrderState {

        /**
         * 待发货
         */
        TO_SHIP(1),

        /**
         * 已发货（待收货）
         */
        SHIPPED(2),

        /**
         * 确认收货
         */
        RECEIVED(3),

        /**
         * 交易完成
         */
        COMPLETED(4),
        ;

        private final int code;
    }

    // ─── 发货模式 ─────────────────────────────────────────────────────────────

    /**
     * upload_shipping_info 发货模式（delivery_mode 字段）
     */
    @Getter
    @AllArgsConstructor
    public enum DeliveryMode {

        /**
         * 统一发货（单个包裹，所有商品装同一物流单）
         */
        UNIFIED(1),

        /**
         * 分拆发货（多个包裹，packages 长度 &gt; 1 时使用）
         */
        SPLIT(2),
        ;

        private final int code;
    }

    // ─── 订单号类型 ───────────────────────────────────────────────────────────

    /**
     * upload_shipping_info order_key.order_number_type 字段
     */
    @Getter
    @AllArgsConstructor
    public enum OrderNumberType {

        /**
         * 商家内部单号（trade_no）
         */
        MERCHANT(1),

        /**
         * 微信支付单号（transaction_id）
         */
        TRANSACTION(2),
        ;

        private final int code;
    }

    // ─── 物流模式 ─────────────────────────────────────────────────────────────

    /**
     * upload_shipping_info logistics_type 字段
     */
    @Getter
    @AllArgsConstructor
    public enum LogisticsType {

        /**
         * 实体快递
         */
        EXPRESS(1),

        /**
         * 同城配送
         */
        LOCAL_DELIVERY(2),

        /**
         * 虚拟商品，无需快递
         */
        VIRTUAL(3),
        ;

        private final int code;
    }

    // ─── 发货上报结果 ──────────────────────────────────────────────────────────

    /**
     * 微信发货信息录入结果（gateway 按 errcode 映射，可重试的失败直接抛异常不走此枚举）
     */
    public enum ShippingResult {

        /**
         * 录入成功（含 errcode=10060002 已发货幂等重投）
         */
        SUCCESS,

        /**
         * 业务失败，需人工在小程序后台补录
         */
        MANUAL,
        ;
    }
}
