package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 余额与 CCI币账户用户列表分页行
 */
@Data
public class PurseUserRpcVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 会员ID
     */
    private Long accountId;

    /**
     * 会员昵称
     */
    private String nickname;

    /**
     * 会员头像
     */
    private String head;

    /**
     * 累计结算金额
     */
    private Money settledAmount;

    /**
     * 可提现金额
     */
    private Money balanceAmount;
}
