package com.newzkl.platform.base.biz.finance.model.cci.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 资金池展示快照
 *
 * <p>S 总资金、V 虚拟资金与当前单价的一次只读结果, 供后台展示</p>
 *
 * @author noah
 */
@Data
public class CciIncomePoolViewDTO {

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
