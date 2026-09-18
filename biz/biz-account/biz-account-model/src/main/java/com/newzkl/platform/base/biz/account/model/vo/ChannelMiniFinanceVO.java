package com.newzkl.platform.base.biz.account.model.vo;


import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

@Data
public class ChannelMiniFinanceVO {

    /**
     * 账号id
     */
    private Long accountId;

    /**
     * 订单笔数
     */
    private Integer orderNumber = 0;

    /**
     * 订单金额
     */
    private Money orderAmount = Money.nullVal();

    /**
     * 维度
     */
    private String dimension;

    /**
     * 收益
     */
    private Money incomeAmount = Money.nullVal();

    /**
     * 利润结算
     */
    private Money profitSettleAmount = Money.nullVal();

    /**
     * 平台服务费
     */
    private Double serviceRatio = 0.0;
}
