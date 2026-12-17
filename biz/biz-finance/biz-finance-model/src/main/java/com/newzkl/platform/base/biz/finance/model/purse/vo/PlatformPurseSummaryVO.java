package com.newzkl.platform.base.biz.finance.model.purse.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 平台钱包账户汇总出参
 *
 * <p>平台端余额账户/CCI 账户 tab 顶部的全平台合计, 账户类型仅支持余额与 CCI 两科目</p>
 *
 * @author noah
 */
@Data
public class PlatformPurseSummaryVO implements Serializable {

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 平台账户总额
     * @ext account_purse 该科目全部用户 amount 合计
     */
    private Money totalAmount;

    /**
     * 待入账金额
     * @ext account_purse_alter_record 该科目全部用户入账金额合计
     */
    private Money pendingEntryAmount;
}
