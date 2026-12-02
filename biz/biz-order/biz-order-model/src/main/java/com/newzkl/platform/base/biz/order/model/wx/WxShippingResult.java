package com.newzkl.platform.base.biz.order.model.wx;

/**
 * 微信发货信息录入结果
 *
 * <p>成功 / 需人工 / 可重试 三分, 由 gateway 按 errcode 映射; 可重试的失败直接抛异常交 MQ 重试, 不走本枚举</p>
 *
 * @author KC
 */
public enum WxShippingResult {

    /**
     * 录入成功(含 10060002 已发货的幂等重投)
     */
    SUCCESS,

    /**
     * 业务失败, 需人工在小程序后台补录
     */
    MANUAL
}
