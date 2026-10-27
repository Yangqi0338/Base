package com.newzkl.platform.base.biz.finance.model.pay.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 支付单重新发起请求
 *
 * @author KC
 */
@Data
public class PaymentRepayCommand implements Serializable {

    /**
     * 原支付单号
     */
    @NotBlank
    private String tradeNo;
}
