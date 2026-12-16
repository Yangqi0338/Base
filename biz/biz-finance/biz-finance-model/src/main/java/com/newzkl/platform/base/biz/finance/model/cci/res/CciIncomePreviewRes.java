package com.newzkl.platform.base.biz.finance.model.cci.res;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * CCI 换算只读预览结果
 *
 * <p>预算数量: 与入参金额一一对应, 两位小数向下取整; 非实际发放口径</p>
 *
 * @author noah
 */
@Data
public class CciIncomePreviewRes {

    /**
     * CCI 数量列表
     * @ext 与入参金额顺序一致, 两位小数向下取整
     */
    private List<BigDecimal> quantities;
}
