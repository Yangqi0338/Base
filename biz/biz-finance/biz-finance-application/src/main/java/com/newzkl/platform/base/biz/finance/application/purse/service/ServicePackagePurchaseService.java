package com.newzkl.platform.base.biz.finance.application.purse.service;

import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.ServicePackagePurchaseReq;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;

/**
 * 服务套餐购买应用服务
 *
 * <p>负责套餐校验、同等级续费判断、营销金/免费分支与权益激活; 三方支付仅返回支付入参,
 * 回调到达后按当前套餐配置激活权益</p>
 *
 * @author KC
 */
public interface ServicePackagePurchaseService {

    /**
     * 供应商购买服务套餐
     *
     * <p>免费套餐与营销金支付即时完成并返回 null; 三方支付返回待拉起支付入参</p>
     *
     * @param req 购买入参
     * @return 三方支付入参; 即时完成返回 null
     */
    OrderPayReq purchase(ServicePackagePurchaseReq req);

    /**
     * 三方支付成功回调激活权益
     *
     * <p>按支付单定位套餐并读取当前配置; 若当前权益等级不同, 权益域拒绝激活,
     * 这里只记录错误不抛出, 保持支付单成功供人工退款/核查</p>
     *
     * @param tradeOrder 支付单
     */
    void activateFromPay(TradeOrderInfoRes tradeOrder);
}
