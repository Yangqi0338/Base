package com.newzkl.platform.base.biz.order.domain.service;

/**
 * 微信小程序发货信息上报领域服务
 *
 * @author KC
 */
public interface WxShippingDomain {

    /**
     * 上报订单发货信息到微信
     *
     * <p>仅 C 端微信小程序支付订单上报; 需人工处理的情形记 ERROR 日志后返回, 不抛异常;
     * 网络 / 微信繁忙等可重试异常原样上抛, 由 MQ 重投</p>
     *
     * @param orderNo 交易单号
     * @param resend  是否重新发货(改物流触发)
     */
    void upload(String orderNo, boolean resend);
}
