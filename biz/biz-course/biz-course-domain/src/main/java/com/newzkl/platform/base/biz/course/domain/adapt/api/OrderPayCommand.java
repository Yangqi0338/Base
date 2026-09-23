package com.newzkl.platform.base.biz.course.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 订单支付出站入参
 *
 * <p>迁移自旧 {@code com.zkl.scm.finance.rpc.model.req.OrderPayReq} 被 set 的字段。
 * 课程购买与礼包购买各自持有独立出站端口副本(跨域禁共享 model), 结构一致。</p>
 *
 * @author KC
 */
@Data
public class OrderPayCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 订单号 (课程无独立业务单, 不传则 finance 侧 payment.order_no 为空)
     */
    private String orderNo;

    /**
     * 消费类型编码
     */
    private EarningsEnum.ConsumeType consumeType;

    /**
     * 订单金额(分)
     */
    private Money orderAmount;

    /**
     * 实付金额(分)
     */
    private Money payAmount;

    /**
     * 订单描述
     */
    private String orderInfo;

    /**
     * 商品描述
     */
    private String goodsInfo;

    /**
     * 下单账号ID
     */
    private Long accountId;

    /**
     * 账号名
     */
    private String accountName;

    /**
     * 支付方式 1-微信支付 2-支付宝支付
     */
    private PaymentEnum.PayType payType;
}
