package com.newzkl.platform.base.biz.finance.model.pay.res.huifu;

import com.newzkl.platform.base.biz.finance.model.pay.res.TradeBaseRes;
import lombok.Data;

@Data
public class HuiFuRefundRes extends TradeBaseRes {

    /**
     * 交易请求日期 yyyyMMdd
     */
    private String tradeDate;

    /**
     * 实际退款金额
     */
    private Double actualRefundAmount;

    /**
     * 交易状态: S 成功 / P 处理中 / F 失败
     *
     * <p>resp_code 处理成功时实际退款结果以该字段为准</p>
     */
    private String transStat;

}
