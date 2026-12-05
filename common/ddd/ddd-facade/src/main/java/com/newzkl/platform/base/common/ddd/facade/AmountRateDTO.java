package com.newzkl.platform.base.common.ddd.facade;

import lombok.Data;

import java.io.Serializable;

/**
 * 金额-费率阶梯项
 *
 * @author KC
 */
@Data
public class AmountRateDTO implements Serializable {

    /**
     * 阶梯金额 (分)
     */
    private Integer amount;

    /**
     * 费率
     */
    private Double rate;
}
