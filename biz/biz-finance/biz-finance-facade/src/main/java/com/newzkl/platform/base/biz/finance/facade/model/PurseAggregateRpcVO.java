package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 钱包科目全量账户汇总出参
 */
@Data
public class PurseAggregateRpcVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 当前余额合计
     */
    private Money amount;

    /**
     * 累计入账合计
     */
    private Money totalAmount;

    /**
     * 单席费用 (仅商品席位科目有值)
     */
    private Money seatPrice;

    /**
     * 待入账金额 (仅余额与 CCI币账户)
     */
    private Money pendingEntryAmount;
}
