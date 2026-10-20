package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 售后退款请求 (facade 自带 model, 防腐: 金额 Integer 分)。
 *
 * @author KC
 */
@Data
public class SellAfterRefundReq implements Serializable {

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 退款金额 (分) — C 端原路退实付
     */
    private Money refundAmount;

    /**
     * 渠道商应返毛利 (分)
     *
     * <p>2026-10-20 签字口径 (A3): 渠道商返还"销售价 − 采购价"毛利, 服务费不退。
     * 为 null 表示调用方未升级 (存量链路), {@code PayProvider} 回退旧口径
     * {@code refundAmount + serviceAmount} 兼容。</p>
     */
    private Money marginAmount;

    /**
     * 售后单号
     */
    private String sellAfterOrderNo;

    /**
     * 服务费 (分)
     */
    private Money serviceAmount;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 变动类型码
     */
    private Integer alterType;

    /**
     * 备注
     */
    private Integer remark;
}
