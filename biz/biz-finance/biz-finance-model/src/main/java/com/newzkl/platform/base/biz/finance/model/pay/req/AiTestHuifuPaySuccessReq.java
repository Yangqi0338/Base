package com.newzkl.platform.base.biz.finance.model.pay.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * AI 测试: 模拟汇付支付成功回调
 *
 * @author KC
 */
@Data
public class AiTestHuifuPaySuccessReq {

    /**
     * 平台支付单号
     */
    @NotBlank
    private String tradeNo;

    /**
     * 汇付全局流水号, 可空
     */
    private String hfSeqId;

    /**
     * 成功金额, 元字符串, 必须与支付单 payAmount 一致
     */
    @NotBlank
    private String transAmt;
}
