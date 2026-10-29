package com.newzkl.platform.base.biz.finance.model.pay.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PaymentVO extends BaseRes {

    /**
     * 交易单号
     */
    private String tradeNo;

    /**
     * 订单号
     */
    private String orderNo;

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
     * 支付金额
     */
    private Money payAmount;

    /**
     * 商品金额
     */
    private Money goodsAmount;

    /**
     * 消费类型
     */
    private EarningsEnum.ConsumeType consumeType;

    /**
     * 支付方式
     */
    private PaymentEnum.PayType payType;

    /**
     * 支付凭证
     */
    private String payInfo;

    /**
     * 支付状态: 0待支付, 1支付成功, 2支付失败, 3已关闭
     */
    private PaymentEnum.PayState payState;

    /**
     * 三方交易单号
     */
    private String tripartiteTradeNo;

    /**
     * 订单信息
     */
    private String orderInfo;

    /**
     * 支付时间
     */
    private LocalDateTime payTime;

    /**
     * 支付单取消时间
     *
     * <p>下单时按「创建时间 + 配置 TTL」预写, 随支付单落库;
     * 超时关单与支付凭证有效期共用本时刻</p>
     */
    private LocalDateTime cancelTime;
}
