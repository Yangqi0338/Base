package com.newzkl.platform.base.biz.finance.model.pay.req.huifu;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 汇付支付请求
 *
 * @author niu
 * @date 2025-08-25 17:26:49
 */
@Data
public class HuiFuPayReq {

    /**
     * 交易单号
     */
    private String tradeNo;

    /**
     * 商品描述
     */
    private String goodsInfo;

    /**
     * 交易类型
     */
    private HuifuEnum.HuiFuTradeType tradeType;

    /**
     * 支付金额
     */
    private Money payAmount;

    /**
     * 消费类型
     *
     * @ext 充值类消费在汇付拉起支付前复核单笔充值上下限
     */
    private EarningsEnum.ConsumeType consumeType;

    /**
     * 单笔充值最低金额 (元, 含边界)
     *
     * <p>由 {@code CashPayServiceImpl} 从字典 {@code ORDER_CONFIG} 读取后透传, 仅用于拉起三方前
     * 的上下限复核, 不参与汇付报文; 为空时复核回退默认 1 元</p>
     */
    private BigDecimal rechargeMinAmount;

    /**
     * 单笔充值最高金额 (元, 含边界)
     *
     * <p>同上, 仅用于复核; 为空时回退默认 100000 元</p>
     */
    private BigDecimal rechargeMaxAmount;

    /**
     * 微信用户openId
     */
    private String wxOpenId;
}
