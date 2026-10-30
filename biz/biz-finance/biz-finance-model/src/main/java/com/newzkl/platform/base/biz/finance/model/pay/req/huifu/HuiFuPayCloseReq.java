package com.newzkl.platform.base.biz.finance.model.pay.req.huifu;

import lombok.Data;

/**
 * 汇付扫码交易关单请求
 *
 * @author KC
 */
@Data
public class HuiFuPayCloseReq {

    /**
     * 原交易请求日期 yyyyMMdd
     */
    private String orgReqDate;

    /**
     * 原交易请求流水号 (平台支付单号)
     */
    private String orgReqSeqId;
}
