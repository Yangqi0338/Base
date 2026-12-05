package com.newzkl.platform.base.common.ddd.facade;

import java.io.Serializable;

/**
 * 支付返回基础契约
 *
 * <p>临时收敛: 原 biz-order / biz-finance 各自持有字节级相同副本(防腐), 现统一提到 ddd-model
 * 供跨模块共享, 便于启动与迁移; 后续视分层需要再分发回各域</p>
 *
 * @author KC
 */
public interface PayBaseResult extends Serializable {

    /**
     * 交易单号
     * @return 交易单号, 默认 0
     */
    default String getTradeNo() {
        return "0";
    }

    /**
     * 三方交易单号
     * @return 三方交易单号, 默认 "0"
     */
    default String getThirdTradeNo() {
        return "0";
    }

    /**
     * 支付二维码
     *
     * <p>扫码支付拉起凭据, 由汇付等渠道实现携带 ({@code qrCode} 字段 getter 自动覆盖本默认),
     * 消费方约定: 非空即支付拉起成功</p>
     *
     * @return 二维码链接, 无则 null
     */
    default String getQrCode() {
        return null;
    }

    /**
     * 小程序/JSAPI 支付拉起参数
     *
     * <p>微信小程序等场景无二维码, 返回前端拉起支付的凭据报文 ({@code payInfo} 字段
     * getter 自动覆盖本默认); 与 {@link #getQrCode()} 按支付场景二选一非空</p>
     *
     * @return 拉起参数报文, 无则 null
     */
    default String getPayInfo() {
        return null;
    }
}
