package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.finance.model.xpay.XpayOrderDTO;
import com.newzkl.platform.base.biz.finance.model.xpay.XpaySessionDTO;

/**
 * 微信虚拟支付出站端口
 *
 * <p>覆盖 jscode2session (带 session_key) 与 {@code /xpay/query_order} 订单反查;
 * 小程序凭证沿用 {@code platform.fi.huifu} 的 wx-app-id / wx-app-secret</p>
 *
 * @author noah
 */
public interface XpayApi {

    /**
     * jscode2session 换 openId 与 session_key
     *
     * @param jsCode 前端 wx.login 临时凭证
     * @return openId 与 session_key
     */
    XpaySessionDTO session(String jsCode);

    /**
     * 反查虚拟支付订单
     *
     * <p>发货通知为无签名明文推送, 支付真伪以本接口反查为准; 订单已支付状态为
     * status 2(已支付待发货) / 3(发货中) / 4(已发货)</p>
     *
     * @param openId     用户 openid
     * @param env        环境, 0 现网, 1 沙箱
     * @param outTradeNo 业务订单号
     * @return 订单信息, 查无返回 null
     */
    XpayOrderDTO queryOrder(String openId, int env, String outTradeNo);
}
