package com.newzkl.platform.base.biz.order.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * @author sijiwang
 */
@Data
public class PayMemberOrderCommand {
    /**
     * 订单号
     */
    @NotNull
    private String orderNo;

    /**
     * 支付类型
     * @ext 三方差额部分的支付方式; 余额+CCI 全额抵扣 (无三方部分) 时忽略
     */
    @NotNull
    private PaymentEnum.PayType paymentType;

    /**
     * 是否使用余额抵扣
     * @ext true 时余额优先抵扣, 有多少扣多少 (至多为应付金额); 抵扣金额由服务端按账户快照计算, 前端不传金额
     */
    private Boolean useBalance;

    /**
     * 是否使用 CCI (积分) 抵扣
     * @ext true 时 CCI 在余额之后抵扣差额, 有多少扣多少; 余额+CCI 覆盖全部应付时不需要三方支付
     */
    private Boolean useCci;
}
