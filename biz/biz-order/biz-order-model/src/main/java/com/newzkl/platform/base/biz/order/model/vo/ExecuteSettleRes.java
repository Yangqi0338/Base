package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author muc_fang
 * @Description:
 * @date 2024/1/2915:17
 */
@Data
@NoArgsConstructor
public class ExecuteSettleRes {
    private String settleRecordCode;
    /**
     * 结算单ID
     *
     * <p>9402: job 结算昨日单后按此 ID 打款/追溯</p>
     */
    private Long settleRecordId;
    private Money settleMoneyTotal;
    /**
     * 反向结算单号
     *
     * <p>批次内含 type=2 售后冲正行时生成, 否则为 null</p>
     */
    private String reverseSettleRecordCode;
    /**
     * 反向结算金额
     *
     * <p>负数 (售后冲正额取负), 已包含在 {@code settleMoneyTotal} 净额内</p>
     */
    private Money reverseSettleMoneyTotal;

    /**
     * 兼容原两参调用: 结算单号 + 结算净额
     *
     * @param settleRecordCode 结算单号
     * @param settleMoneyTotal 结算金额 (含反向冲正后的净额)
     */
    public ExecuteSettleRes(String settleRecordCode, Money settleMoneyTotal) {
        this.settleRecordCode = settleRecordCode;
        this.settleMoneyTotal = settleMoneyTotal;
    }
}
