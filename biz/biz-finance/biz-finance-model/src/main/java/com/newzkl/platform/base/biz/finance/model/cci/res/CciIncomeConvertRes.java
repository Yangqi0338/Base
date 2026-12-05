package com.newzkl.platform.base.biz.finance.model.cci.res;

import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 换算结果
 *
 * @author noah
 */
@Data
public class CciIncomeConvertRes {

    /**
     * CCI 数量
     * @ext 两位小数向下取整
     */
    private BigDecimal quantity;

    /**
     * 本次使用单价
     * @ext 元/CCI, 8 位小数
     */
    private BigDecimal unitPrice;
}
