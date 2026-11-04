package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PayFacade;
import com.newzkl.platform.base.biz.order.domain.adapt.api.*;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author KC
 * @date
 */
@Component("orderPayApi")
@Slf4j
@RequiredArgsConstructor
public class PayApiImpl implements PayApi {

    @RpcReference
    private PayFacade payFacade;

    @Override
    public WxMiniPayResult orderPay(OrderPayReq req) {
        PayBaseResult payBaseResult = payFacade.orderPay(req);
        return TransferUtils.transfer(payBaseResult, WxMiniPayResult.class);
    }

    @Override
    public BalancePayResult balancePay(BalancePayReq req) {
        return payFacade.balancePay(req);
    }

    @Override
    public MemberRefundRes sellAfterRefund(SellAfterRefundReq req) {
        return payFacade.sellAfterRefund(req);
    }

    @Override
    public MemberRefundRes sellAfterRefundQuery(SellAfterRefundQueryReq req) {
        return payFacade.sellAfterRefundQuery(req);
    }

    @Override
    public void channelSettle(ChannelSettleReq req) {
        payFacade.channelSettle(req);
    }

    @Override
    public Money supplierSettle(SupplierSettleReq req) {
        return payFacade.supplierSettle(req);
    }
}
