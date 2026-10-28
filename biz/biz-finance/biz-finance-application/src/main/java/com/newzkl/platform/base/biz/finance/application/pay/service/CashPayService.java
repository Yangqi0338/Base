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
     * <p>复用原支付单号与业务字段重新拉起汇付, 不新增支付单; 原支付单已成功或
     * 非微信/微信网页/支付宝时拒绝。每次重发均重置为待支付并刷新最后更新时间,
     * 保证回调可命中、超时任务按本次尝试重新计时。</p>
     *
     * @param tradeNo 原支付单号
     * @return 汇付支付结果 (含二维码或拉起参数)
     */
    HuiFuPayRes repay(String tradeNo);

    /**
     * 关闭超时未支付的支付单
     *
     * <p>逐笔查汇付状态: 成功后不关闭; 处理中也跳过; 失败或初始才关闭。
     * 查询失败跳过, 留待下轮。</p>
     *
     * @param timeoutMinutes 超时分钟数
     * @return 本轮关闭数量
     */
    int closeTimeoutPayments(int timeoutMinutes);

    PayBaseResult supplierPurchaseGoodsSeat(SupplierPurchaseGoodsSeatReq req);

    PayBaseResult channelPurchaseGoodsSeat(ChannelPurchaseGoodsSeatReq req);

    HuiFuPayRes recharge(EarningsEnum.ConsumeType consumeType, PaymentEnum.PayType payType, Money money);
}
