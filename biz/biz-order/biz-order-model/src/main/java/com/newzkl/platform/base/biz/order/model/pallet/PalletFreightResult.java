package com.newzkl.platform.base.biz.order.model.pallet;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 货盘运费计算结果
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletFreightResult {
    /**
     * 运费金额（分）
     */
    private Money freightAmount;
    /**
     * 承运商
     */
    private String carrier;
    /**
     * 预计到达时间（天）
     */
    private Integer estimatedDays;
}