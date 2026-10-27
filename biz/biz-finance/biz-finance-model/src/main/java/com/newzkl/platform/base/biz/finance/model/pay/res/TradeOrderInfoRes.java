package com.newzkl.platform.base.biz.finance.model.pay.res;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author niu
 * @description: 交易单信息
 * @date 2023/12/22 16:11
 */
@Data
public class TradeOrderInfoRes implements Serializable {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 交易单号
     */
    private String tradeNo;

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 下单账号身份
     */
    private AccountEnum.Identity identity;

    /**
     * 订单号 (payment 表 order_no, String; GOODS=order 表 order_no, PICK_PACK=pack 订单 id 数字串)
     */
    private String orderNo;

    /**
     * 客户id
     */
    private PaymentEnum.PayType payType;

    /**
     * 支付金额
     */
    private Money payAmount;

    /**
     * 商品金额
     */
    private Money goodsAmount;

    /**
     * 支付状态
     */
    private PaymentEnum.PayState payState;

    /**
     * 消费类型
     */
    private EarningsEnum.ConsumeType consumeType;

    /**
     * 支付时间
     */
    private LocalDateTime payTime;

    /**
     * 订单信息
     */
    private String orderInfo;
}
