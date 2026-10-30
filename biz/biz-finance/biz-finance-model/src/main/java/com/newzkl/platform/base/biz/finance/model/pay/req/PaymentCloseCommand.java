package com.newzkl.platform.base.biz.finance.model.pay.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 支付单主动关闭请求
 *
 * @author KC
 */
@Data
public class PaymentCloseCommand implements Serializable {

    /**
     * 支付单号
     */
    @NotBlank
    private String tradeNo;
}
