package com.newzkl.platform.base.common.ddd.facade;

import lombok.Data;

/**
 * 三方支付返回具体契约 (facade 自带 model, 防腐)。
 *
 * <p>用于替代 facade 直接返回 {@link PayBaseResult} 接口: 接口类型无法被 RPC 序列化/反序列化,
 * 消费端只能拿到接口默认值 ({@code tradeNo="0"}), 导致支付单号丢失、回调无单可寻。</p>
 *
 * @author KC
 */
@Data
public class PayResult implements PayBaseResult {

    /**
     * 平台交易单号
     */
    private String tradeNo;

    /**
     * 三方交易单号
     */
    private String thirdTradeNo;

    /**
     * 支付二维码 (扫码类支付返回, 与 payInfo 二选一)
     */
    private String qrCode;

    /**
     * 小程序/JSAPI 拉起参数 (与 qrCode 二选一)
     */
    private String payInfo;
}
