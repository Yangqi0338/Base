package com.newzkl.platform.base.biz.finance.model.purse.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 钱包科目全量账户聚合结果
 */
@Data
public class PurseAggregateDTO {

    /**
     * 当前余额合计
     */
    private Money amount;

    /**
     * 累计入账合计
     */
    private Money totalAmount;

    /**
     * 待入账金额 (仅余额与 CCI币账户)
     */
    private Money pendingEntryAmount;
}
