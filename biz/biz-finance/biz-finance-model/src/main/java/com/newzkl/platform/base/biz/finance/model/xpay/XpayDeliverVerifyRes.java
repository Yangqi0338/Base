package com.newzkl.platform.base.biz.finance.model.xpay;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 虚拟支付发货通知核验结果
 *
 * <p>核验通过后交由编排层走通用充值链路入账</p>
 *
 * @author noah
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class XpayDeliverVerifyRes {

    /**
     * 业务订单号 (outTradeNo)
     */
    private String outTradeNo;

    /**
     * 充值幂等键
     */
    private String bizNo;

    /**
     * 充值目标账号 ID
     */
    private Long accountId;

    /**
     * 充值金额, 单位分
     */
    private Long amountFen;
}
