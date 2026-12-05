package com.newzkl.platform.base.biz.finance.model.cci.res;

import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 资金池查询出参
 *
 * @author noah
 */
@Data
public class CciIncomePoolRes {

    /**
     * 总资金 S
     */
    private BigDecimal totalCapital;

    /**
     * 虚拟资金 V
     */
    private BigDecimal virtualCapital;

    /**
     * 当前单价
     * @ext V 大于 0 时取 S/V, 否则取配置初始单价 D1; D1 未配置时为空
     */
    private BigDecimal unitPrice;
}
