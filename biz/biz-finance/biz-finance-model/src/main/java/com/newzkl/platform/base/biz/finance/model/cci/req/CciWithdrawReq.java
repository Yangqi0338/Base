package com.newzkl.platform.base.biz.finance.model.cci.req;

import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 币提现到金豆换算入参
 *
 * <p>按资金池当前单价把提现数量换算为提现金额, 记录号仅用于日志追溯</p>
 *
 * @author noah
 */
@Data
public class CciWithdrawReq {

    /**
     * 业务幂等记录号
     */
    private String bizNo;

    /**
     * 提现数量
     * @ext 两位小数
     */
    private BigDecimal quantity;
}
