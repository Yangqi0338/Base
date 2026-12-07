package com.newzkl.platform.base.biz.finance.model.purse.req;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 币提现到金豆请求
 *
 * <p>分销中心会员把 CCI币账户数量按资金池单价提现到金豆余额, 提现方取当前登录会员</p>
 *
 * @author noah
 */
@Data
public class CciCoinWithdrawReq {

    /**
     * 提现数量
     * @ext 大于 0, 最多两位小数
     */
    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = 16, fraction = 2)
    private BigDecimal quantity;

    /**
     * 幂等键
     *
     * <p>前端生成的提现操作单号, 同一提现意图重复提交落同键, 后端查重跳过</p>
     */
    @NotBlank
    private String bizNo;
}
