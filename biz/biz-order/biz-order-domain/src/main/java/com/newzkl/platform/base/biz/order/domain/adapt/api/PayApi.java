package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.*;
import org.springframework.transaction.annotation.Transactional;

/**
 * 余额支付出站端口
 *
 * @author KC
 */
public interface PayApi {

    /**
     * 余额支付
     * @param req
     * @return
     */
    BalancePayResult balancePay(BalancePayReq req);

    /**
     * 订单支付
     * @param req
     * @return
     */
    WxMiniPayResult orderPay(OrderPayReq req);

    /**
     * 渠道商结算
     *
     * <p>订单完成后将订单收益转入渠道商收益账户
     *
     * @param req 结算请求(客户/金额/关联结算单)
     */
    void channelSettle(ChannelSettleReq req);

    /**
     * 售后退款
     *
     * <p>渠道商取消未支付订单时发起原路退款
     *
     * @param req 退款请求(订单单号/售后单号)
     * @return 退款结果, 含退款警告信息
     */
    MemberRefundRes sellAfterRefund(SellAfterRefundReq req);

    /**
     * 售后退款结果查询
     *
     * <p>汇付退款受理为处理中时, 按三方退款单号查询退款实际结果
     *
     * @param req 查询请求(三方退款单号)
     * @return 退款结果, 含实际退款状态与警告信息
     */
    MemberRefundRes sellAfterRefundQuery(SellAfterRefundQueryReq req);


    /**
     * 供应商结算打款
     *
     * @param req 结算请求
     * @return 本次划入保证金的金额, 回写结算单 depositAmount
     */
    Money supplierSettle(SupplierSettleReq req);


}
