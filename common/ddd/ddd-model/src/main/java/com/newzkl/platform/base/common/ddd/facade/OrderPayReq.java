package com.newzkl.platform.base.common.ddd.facade;


import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * @author niu
 * @description: 订单支付请求
 * @date 2023/12/19 15:08
 */
@Data
public class OrderPayReq implements Serializable {

    /**
     * 订单号
     */
    private String orderNo;
    private AccountEnum.Identity identity;

    /**
     * 消费类型
     */
    private EarningsEnum.ConsumeType consumeType;

    /**
     * 订单金额
     */
    private Money orderAmount;

    /**
     * 支付金额
     */
    private Money payAmount;

    /**
     * 订单信息(用于系统内部查看)
     */
    private String orderInfo;

    /**
     * 用户拉起支付看到的
     */
    private String goodsInfo;

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 手机号
     */
    private String accountMobile;

    /**
     * 注册时间。用户在商户系统中的注册时间， 格式须为yyyyMMddHHmmss， 24小时制。
     */
    private String registerTime;


    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 支付方式
     */
    private PaymentEnum.PayType payType;

    /**
     * 支付单号
     */
    private String tradeNo;

    /**
     * 渠道商id
     */
    private Long channelId;

    /**
     * 微信支付场景 (仅 payType=微信 时生效)
     *
     * <p>为空按小程序下单 ({@code T_MINIAPP}, 需 wxOpenId); 网页端扫码入口须显式传
     * {@code T_NATIVE}, 否则拿不到可扫的二维码链接。</p>
     */
    private HuifuEnum.HuiFuTradeType wxTradeType;

    /**
     * 微信用户openId
     */
    private String wxOpenId;
}
