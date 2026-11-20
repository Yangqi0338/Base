package com.newzkl.platform.base.biz.finance.application.pay.service;

import com.newzkl.platform.base.biz.finance.model.purse.req.BlockchainPackagePurchaseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ServicePackagePurchaseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseComputingPackageReq;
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
     * 供应商算力套餐购买支付编排
     *
     * <p>营销金余额或免费套餐即时结算完成, 直接回余额支付成功结果;
     * 三方支付拉起汇付返回支付凭证</p>
     *
     * @param req 套餐ID + 支付方式
     * @return 余额支付返回支付成功结果, 三方支付返回汇付支付结果
     */
    PayBaseResult supplierPurchaseComputingPackage(SupplierPurchaseComputingPackageReq req);

    /**
     * 供应商服务套餐购买支付编排
     *
     * <p>免费套餐或营销金余额即时结算完成, 直接回余额支付成功结果;
     * 三方支付拉起汇付返回支付凭证, 回调按当前套餐配置激活权益</p>
     *
     * @param req 套餐ID + 支付方式
     * @return 余额支付返回支付成功结果, 三方支付返回汇付支付结果
     */
    PayBaseResult supplierPurchaseServicePackage(ServicePackagePurchaseReq req);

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
     * 按原支付单回放支付凭证
     *
     * <p>汇付以 {@code req_seq_id} 为幂等键, 同一支付单号不可重复调用 jspay (会返回
     * {@code 20000000 重复交易}), 且无「重取支付 url」接口。故重新支付改为回放首次拉起时
     * 落库的支付凭证: 微信小程序返回 {@code payInfo} 拉起参数, 微信网页/支付宝返回
     * {@code qrCode} 支付链接, 全程不调用三方。</p>
     *
     * <p>原支付单已成功或已关闭、凭证缺失、或已过 {@code cancel_time} (下单时按 Nacos
     * {@code platform.fi.payment.cancel-minutes} 预写) 时拒绝, 提示用户重新下单。
     * 回放不产生新交易, 不刷新支付单状态与更新时间。</p>
     *
     * @param tradeNo 原支付单号
     * @return 汇付支付结果 (含 payInfo 或 qrCode)
     */
    HuiFuPayRes repay(String tradeNo);

    /**
     * 主动关闭待支付支付单
     *
     * <p>仅 {@code PENDING} 可关闭; 先查汇付状态, 已成功或处理中拒绝,
     * 失败或初始才置为 {@code CLOSED}。已关闭幂等返回, 查询失败拒绝。</p>
     *
     * @param tradeNo 支付单号
     */
    /**
     * 主动关闭待支付支付单
     *
     * <p>仅改平台支付单状态, 不调用汇付关单: {@code PENDING -> CLOSED}。
     * 已关闭幂等返回, 已成功拒绝。</p>
     *
     * @param tradeNo 支付单号
     */
    void closePayment(String tradeNo);

    /**
     * 关闭已到取消时刻的待支付支付单
     *
     * <p>取消时刻由支付单落库时预写 ({@code create_time + 配置 TTL})。
     * 只关平台支付单, 不查汇付状态、不调汇付关单; 到期待支付单一律置 {@code CLOSED}。</p>
     *
     * @return 本轮关闭数量
     */
    int closeTimeoutPayments();

    PayBaseResult supplierPurchaseGoodsSeat(SupplierPurchaseGoodsSeatReq req);

    PayBaseResult channelPurchaseGoodsSeat(ChannelPurchaseGoodsSeatReq req);

    /**
     * 供应商购买区块链套餐支付编排
     *
     * <p>营销金余额支付即时结算完成, 直接回余额支付成功结果;
     * 三方支付拉起汇付返回支付凭证, 回调侧按订单快照入账</p>
     *
     * @param req 购买入参 (supplierId / packageId / payType)
     * @return 余额支付返回支付成功结果, 三方支付返回汇付支付结果
     */
    PayBaseResult supplierPurchaseBlockchainPackage(BlockchainPackagePurchaseReq req);

    /**
     * 渠道商购买区块链套餐支付编排
     *
     * <p>采购金余额支付即时结算完成, 直接回余额支付成功结果;
     * 三方支付拉起汇付返回支付凭证, 回调侧按订单快照入账</p>
     *
     * @param req 购买入参 (channelId / packageId / payType)
     * @return 余额支付返回支付成功结果, 三方支付返回汇付支付结果
     */
    PayBaseResult channelPurchaseBlockchainPackage(BlockchainPackagePurchaseReq req);

    HuiFuPayRes recharge(EarningsEnum.ConsumeType consumeType, PaymentEnum.PayType payType, Money money);
}
