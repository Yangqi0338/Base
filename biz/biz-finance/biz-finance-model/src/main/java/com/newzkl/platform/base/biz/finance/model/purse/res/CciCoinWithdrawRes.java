package com.newzkl.platform.base.biz.finance.model.purse.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 币提现到金豆结果
 *
 * <p>提现金额为未扣手续费的全额, 金豆到账金额为扣除手续费后的净额</p>
 *
 * @author noah
 */
@Data
public class CciCoinWithdrawRes {

    /**
     * 提现数量
     */
    private BigDecimal quantity;

    /**
     * 提现使用单价
     * @ext 提现前资金池单价, 8 位小数
     */
    private BigDecimal unitPrice;

    /**
     * 提现金额
     * @ext 未扣手续费的全额, 资金池回写基数
     */
    private Money grossAmount;

    /**
     * 提现手续费
     */
    private Money feeAmount;

    /**
     * 金豆到账金额
     */
    private Money creditedAmount;

    /**
     * 提现后单价
     * @ext 资金池回写后单价, 8 位小数
     */
    private BigDecimal newUnitPrice;
}
