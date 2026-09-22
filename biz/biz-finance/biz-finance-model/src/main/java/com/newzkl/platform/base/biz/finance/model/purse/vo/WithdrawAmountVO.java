package com.newzkl.platform.base.biz.finance.model.purse.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

/**
 * @author niu
 * @description: 提现记录vo
 * @date 2023/12/27 15:28
 */
@Data
public class WithdrawAmountVO {

    /** 角色 */
    private AccountEnum.Identity identity;

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 金额
     */
    private Money totalAmount;

    /**
     * 可提现金额
     */
    private Money amount;

    /**
     * 冻结金额
     */
    private String blockAmount;

    /**
     * 提现配置
     */
    private WithdrawConfigVO config;

    /**
     * 汇付开户状态
     *
     * @ext 取自 account_tripartite_purse.user_status, 未开户时为 null
     */
    private PurseEnum.TripartitePurchaseStatus userStatus;
}
