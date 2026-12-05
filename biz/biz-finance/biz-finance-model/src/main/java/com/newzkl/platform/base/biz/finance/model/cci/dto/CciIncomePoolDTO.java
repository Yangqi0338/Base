package com.newzkl.platform.base.biz.finance.model.cci.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 资金池数据
 *
 * <p>全局单行: 总资金 S 与虚拟资金 V 初始均为 0, 换算后原子回写</p>
 *
 * @author noah
 */
@Data
public class CciIncomePoolDTO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 总资金 S
     * @ext 高精度小数, 初始 0
     */
    private BigDecimal totalCapital;

    /**
     * 虚拟资金 V
     * @ext 高精度小数, 初始 0
     */
    private BigDecimal virtualCapital;
}
