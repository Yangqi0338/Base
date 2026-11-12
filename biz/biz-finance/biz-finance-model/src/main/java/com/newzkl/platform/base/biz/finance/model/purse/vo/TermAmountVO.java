package com.newzkl.platform.base.biz.finance.model.purse.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 期限金额 值对象
 */
@Data
public class TermAmountVO {

    /**
     * 时间
     */
    private PurseEnum.TermType type;

    /**
     * 时间
     */
    private LocalDateTime time;

    /**
     * 金额
     */
    private Money amount;

    /**
     * 金额
     */
    private Money totalAmount;
}
