package com.newzkl.platform.base.biz.finance.facade;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.facade.model.PaymentRecordRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PaymentRecordRpcVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.*;

/**
 * 余额支付对外契约 (facade 自带 model, 防腐: 不暴露内部 model)。
 *
 * @author niu
 * @date 2024/1/10 10:15
 */
public interface PayFacade {

    /**
     * 订单支付
     *
     * <p>返回具体 DTO 而非 {@link PayBaseResult} 接口: 接口无法被 RPC 序列化, 消费端会退化成默认值
     * (tradeNo="0"), 支付单号/二维码随之丢失。</p>
     *
     * @param req 下单支付入参
     * @return 支付结果(平台单号/三方单号/二维码/拉起参数)
     */
    PayResult orderPay(OrderPayReq req);

    BalancePayResult balancePay(BalancePayReq req);

    MemberRefundRes sellAfterRefund(SellAfterRefundReq req);

    /**
     * 售后退款结果查询
     *
     * <p>退款接口返回处理中时, 按三方退款单号查询退款实际结果
     *
     * @param req 查询请求(三方退款单号)
     * @return 退款结果, refundState 为实际退款状态
     */
    MemberRefundRes sellAfterRefundQuery(SellAfterRefundQueryReq req);

    void channelSettle(ChannelSettleReq req);

    /**
     * 供应商结算入账
     *
     * @param req 结算请求, 含 settleAmount / joinSettleOrderNo
     * @return 本次划入保证金(PROMISE)的金额, 无抽成或反向结算为 {@code Money.ZERO}
     */
    Money supplierSettle(SupplierSettleReq req);

    /**
     * 全量支付记录分页
     *
     * <p>支持按消费类型 (采购金充值/商品席位购买)、订单号、支付状态与支付时间区间筛选,
     * 不限定账号范围</p>
     *
     * @param query 支付记录查询
     * @return 支付记录分页
     */
    Page<PaymentRecordRpcVO> queryPaymentRecordPage(PaymentRecordRpcQuery query);

}
