package com.newzkl.platform.base.biz.order.facade.model.order;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 订单渠道商支付 RPC 入参
 *
 * <p>钱包扣减主体按支付身份区分渠道商与脉脉通渠道商</p>
 *
 * @author KC
 */
@Data
public class OrderChannelPayRpcReq implements Serializable {

    /**
     * 支付单身份
     * @ext 余额扣减钱包主体
     */
    private AccountEnum.Identity identity;

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * 构造订单渠道商支付 RPC 入参
     *
     * @param identity 支付单身份
     * @param orderNo  交易单号
     * @return 订单渠道商支付 RPC 入参
     */
    public static OrderChannelPayRpcReq of(AccountEnum.Identity identity, String orderNo) {
        OrderChannelPayRpcReq param = new OrderChannelPayRpcReq();
        param.setIdentity(identity);
        param.setOrderNo(orderNo);
        return param;
    }
}
