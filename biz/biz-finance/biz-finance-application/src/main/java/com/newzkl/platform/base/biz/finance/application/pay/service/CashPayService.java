package com.newzkl.platform.base.biz.finance.application.pay.service;

import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.common.ddd.facade.PayBaseResult;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;

/**
 * 现金支付编排接口
 *
 * @author niu
 */
public interface CashPayService {

    /**
     * 更新支付状态
     *
     * @param tradeNo      交易号
     * @param thirdOrderNo 三方订单号
     */
    void alterPayState(String tradeNo, String thirdOrderNo, String transactionAmount);
    /**
     * 拉起三方现金支付
     *
     * <p>按订单号加分布式锁 + 结果缓存做幂等, 重复拉起直接返回缓存结果。</p>
     *
     * @param req 支付入参
     * @return 汇付支付结果 (含二维码)
     */
    HuiFuPayRes orderPay(OrderPayReq req);

    /**
     * 按原支付单重新发起汇付支付
     *
     * <p>沿用原支付单的订单号、消费类型、金额、身份与支付方式, 生成新的支付单并拉起汇付;
     * 原支付单已成功或非微信/支付宝时拒绝。</p>
     *
     * @param tradeNo 原支付单号
     * @return 汇付支付结果 (含二维码或拉起参数)
     */
    HuiFuPayRes repay(String tradeNo);

    PayBaseResult supplierPurchaseGoodsSeat(SupplierPurchaseGoodsSeatReq req);

    PayBaseResult channelPurchaseGoodsSeat(ChannelPurchaseGoodsSeatReq req);

    HuiFuPayRes recharge(EarningsEnum.ConsumeType consumeType, PaymentEnum.PayType payType, Money money);
}
