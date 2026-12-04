package com.newzkl.platform.base.biz.finance.application.purse.service;

import com.newzkl.platform.base.biz.finance.model.purse.req.VirtualRechargeOrderReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualPayParamsRes;

/**
 * 微信虚拟支付充值编排
 *
 * <p>下单/通知核验下沉 {@code XpayRechargeDomain}; 仅支撑小程序虚拟支付上架审核流程, 不做账务入账</p>
 *
 * @author noah
 */
public interface XpayRechargeService {

    /**
     * 创建虚拟支付充值单
     *
     * <p>充值目标为当前登录账号, 按前端传价格匹配配置档位</p>
     *
     * @param req 充值价格、wx.login 临时凭证与幂等键
     * @return wx.requestVirtualPayment 直传参数
     */
    VirtualPayParamsRes createOrder(VirtualRechargeOrderReq req);

    /**
     * 处理道具发货通知
     *
     * <p>核验通过后仅标记充值单已处理, 不做账务入账; 非本业务事件/重复通知静默返回;
     * 核验失败抛出 {@code PlatformException}, 由调用方决定微信应答</p>
     *
     * @param body 发货通知报文 (明文 JSON)
     */
    void handleDeliverNotify(String body);
}
